"""Agent de revue de code HERGO (pipeline agentique).

Lancé sur chaque pull request par .github/workflows/agent-revue.yml. L'agent (Claude) lit les
modifications et les fichiers du commit de la PR, puis rédige une revue. Il ne lance jamais le code
de la PR et n'a aucun droit d'écriture : un job séparé publie la revue.

Garde-fous :
- outils en lecture seule, limités au commit de la PR (pas de .env ni de clé) ;
- nombre d'appels au modèle plafonné (config.json : max_iterations) ;
- chaque étape est tracée dans un fichier JSON Lines (preuve d'exécution).

Usage :
    python revue_agent.py --base <sha> --head <sha> --sortie revue.md --trace trace.jsonl
    python revue_agent.py --verifier-outils   # vérifie les outils sans appeler l'API
"""
import argparse
import fnmatch
import json
import os
import subprocess
import sys
import time
from pathlib import Path

DOSSIER_AGENT = Path(__file__).resolve().parent
RACINE = DOSSIER_AGENT.parents[1]  # racine du dépôt
CONFIG = json.loads((DOSSIER_AGENT / "config.json").read_text(encoding="utf-8"))
LIMITES = CONFIG["limites"]
EXCLUSIONS_GIT = [
    ":(exclude,glob).env", ":(exclude,glob)**/.env",
    ":(exclude,glob).env.*", ":(exclude,glob)**/.env.*",
    ":(exclude,glob)*.pem", ":(exclude,glob)**/*.pem",
    ":(exclude,glob)*.key", ":(exclude,glob)**/*.key",
    ":(exclude,glob)id_rsa*", ":(exclude,glob)**/id_rsa*",
]

class Trace:
    """Journal JSON Lines de l'exécution (une ligne par événement)."""

    def __init__(self, chemin: Path | None):
        self.fichier = chemin.open("w", encoding="utf-8") if chemin else None
        self.debut = time.monotonic()

    def ecrire(self, evenement: str, **donnees):
        ligne = {"t": round(time.monotonic() - self.debut, 2), "evenement": evenement, **donnees}
        if self.fichier:
            self.fichier.write(json.dumps(ligne, ensure_ascii=False) + "\n")
            self.fichier.flush()
        print(f"[{ligne['t']:>7}s] {evenement} {json.dumps(donnees, ensure_ascii=False)[:200]}", file=sys.stderr)


def tronquer(texte: str, limite: int) -> str:
    return texte if len(texte) <= limite else texte[:limite] + f"\n… [tronqué : {len(texte) - limite} caractères de plus]"


def git(*args: str) -> str:
    resultat = subprocess.run(["git", *args], cwd=RACINE, capture_output=True, text=True, timeout=60)
    if resultat.returncode != 0:
        raise RuntimeError(resultat.stderr.strip() or f"git {' '.join(args)} a échoué")
    return resultat.stdout


def chemin_pr_valide(chemin: str) -> str | None:
    """Valide un chemin relatif du dépôt et refuse les emplacements sensibles."""
    normalise = chemin.replace("\\", "/")
    parties = normalise.split("/")
    if not normalise or normalise.startswith("/") or any(p in ("", ".", "..") for p in parties):
        return None
    if any(p.lower() == ".git" for p in parties):
        return None
    nom = parties[-1]
    if any(fnmatch.fnmatch(nom, motif) for motif in CONFIG["fichiers_interdits"]):
        return None
    return normalise


def creer_outils(base: str, head: str, trace: Trace):
    """Construit les outils de l'agent. Ce sont des fonctions Python ordinaires ;
    le SDK les transforme en outils avec beta_tool (schéma déduit des annotations et docstrings)."""
    def tracer(fonction):
        def enveloppe(**kwargs):
            debut = time.monotonic()
            try:
                resultat = fonction(**kwargs)
                statut = "ok"
            except Exception as erreur:  # une erreur d'outil est renvoyée au modèle, pas levée
                resultat = f"Erreur : {erreur}"
                statut = "erreur"
            trace.ecrire("outil", nom=fonction.__name__, entree=kwargs, statut=statut,
                         taille_resultat=len(resultat), duree=round(time.monotonic() - debut, 2))
            return resultat
        enveloppe.__name__ = fonction.__name__
        enveloppe.__doc__ = fonction.__doc__
        enveloppe.__annotations__ = fonction.__annotations__
        enveloppe.__wrapped__ = fonction
        return enveloppe

    @tracer
    def lire_modifications() -> str:
        """Renvoie la liste des fichiers modifiés par la pull request, puis le diff complet."""
        stat = git("diff", "--stat", f"{base}...{head}", "--", ".", *EXCLUSIONS_GIT)
        diff = git("diff", "--unified=3", f"{base}...{head}", "--", ".", *EXCLUSIONS_GIT)
        return tronquer(f"Fichiers modifiés :\n{stat}\nDiff :\n{diff}", LIMITES["diff_caracteres"])

    @tracer
    def lire_fichier(chemin: str, ligne_debut: int = 1, ligne_fin: int = 200) -> str:
        """Lit un fichier du dépôt avec ses numéros de ligne.

        Args:
            chemin: Chemin relatif à la racine du dépôt, par exemple hergo-back-spring/pom.xml.
            ligne_debut: Première ligne à lire (commence à 1).
            ligne_fin: Dernière ligne à lire ; au plus 400 lignes par lecture.
        """
        chemin_valide = chemin_pr_valide(chemin)
        if chemin_valide is None:
            return "Refusé : ce fichier peut contenir des secrets."
        resultat = subprocess.run(["git", "show", f"{head}:{chemin_valide}"], cwd=RACINE,
                                  capture_output=True, text=True, timeout=60)
        if resultat.returncode != 0:
            return f"Fichier introuvable : {chemin}"
        lignes = resultat.stdout.splitlines()
        debut = max(1, ligne_debut)
        fin = min(len(lignes), ligne_fin, debut + LIMITES["lignes_par_lecture"] - 1)
        extrait = "\n".join(f"{n:>5}  {lignes[n - 1]}" for n in range(debut, fin + 1))
        return f"{chemin} (lignes {debut}-{fin} sur {len(lignes)})\n{extrait}"

    @tracer
    def rechercher(motif: str, dossier: str = ".") -> str:
        """Cherche une expression régulière dans les fichiers suivis par Git (git grep).

        Args:
            motif: Expression régulière à chercher, par exemple existsOverlappingReservation.
            dossier: Dossier où chercher, relatif à la racine du dépôt.
        """
        dossier_valide = "" if dossier == "." else chemin_pr_valide(dossier)
        if dossier_valide is None:
            return "Refusé : le dossier sort du dépôt."
        resultat = subprocess.run(
            ["git", "grep", "-n", "-I", "-E", "-e", motif, head, "--",
             dossier_valide or ".", *EXCLUSIONS_GIT],
            cwd=RACINE, capture_output=True, text=True, timeout=60)
        if resultat.returncode == 1:
            return "Aucun résultat."
        if resultat.returncode != 0:
            return f"Recherche impossible : {resultat.stderr.strip()}"
        lignes = resultat.stdout.splitlines()
        reste = len(lignes) - LIMITES["resultats_recherche"]
        texte = "\n".join(lignes[:LIMITES["resultats_recherche"]])
        return texte + (f"\n… {reste} résultats de plus, affinez le motif." if reste > 0 else "")

    return [lire_modifications, lire_fichier, rechercher]


def lancer_revue(base: str, head: str, sortie: Path, trace: Trace) -> None:
    import anthropic
    from anthropic import beta_tool

    if not (os.environ.get("ANTHROPIC_API_KEY") or os.environ.get("ANTHROPIC_AUTH_TOKEN")):
        # Pull request ouverte depuis un fork, ou secret non configuré : on n'appelle pas l'API
        trace.ecrire("desactive", raison="aucune clé API disponible")
        print("Agent désactivé : aucune clé API (secret ANTHROPIC_API_KEY absent).", file=sys.stderr)
        return

    client = anthropic.Anthropic()
    outils = [beta_tool(outil) for outil in creer_outils(base, head, trace)]
    instructions = (DOSSIER_AGENT / "instructions.md").read_text(encoding="utf-8")
    trace.ecrire("debut", modele=CONFIG["modele"], effort=CONFIG["effort"], base=base, head=head)

    tokens_entree = tokens_sortie = 0
    dernier = None
    try:
        runner = client.beta.messages.tool_runner(
            model=CONFIG["modele"],
            max_tokens=CONFIG["max_tokens"],
            max_iterations=CONFIG["max_iterations"],
            system=instructions,
            output_config={"effort": CONFIG["effort"]},
            # En cas de refus du modèle principal, l'API relance la requête sur un modèle de repli
            betas=["server-side-fallback-2026-07-01"],
            fallbacks="default",
            tools=outils,
            messages=[{"role": "user", "content":
                       "Fais la revue de cette pull request. Commence par lire les modifications."}],
        )
        for message in runner:
            dernier = message
            tokens_entree += message.usage.input_tokens or 0
            tokens_sortie += message.usage.output_tokens or 0
            appels = [bloc.name for bloc in message.content if bloc.type == "tool_use"]
            trace.ecrire("message", stop_reason=message.stop_reason, outils_demandes=appels,
                         tokens_entree=message.usage.input_tokens, tokens_sortie=message.usage.output_tokens)
    except anthropic.AuthenticationError:
        texte = "La revue automatique n'a pas pu démarrer : clé API invalide."
    except anthropic.RateLimitError:
        texte = "La revue automatique a été interrompue : limite de débit de l'API atteinte."
    except anthropic.APIStatusError as erreur:
        texte = f"La revue automatique a échoué : erreur de l'API ({erreur.status_code})."
    except anthropic.APIConnectionError:
        texte = "La revue automatique a échoué : l'API est injoignable."
    except Exception as erreur:  # filet de sécurité : la pull request reçoit quand même un retour
        trace.ecrire("erreur", type=type(erreur).__name__, message=str(erreur)[:300])
        texte = f"La revue automatique a échoué : erreur inattendue ({type(erreur).__name__})."
    else:
        texte = "\n".join(bloc.text for bloc in dernier.content if bloc.type == "text") if dernier else ""
        if dernier is None or dernier.stop_reason == "tool_use":
            texte += ("\n\n> **Revue incomplète** : la limite de "
                      f"{CONFIG['max_iterations']} appels au modèle a été atteinte.")
        elif dernier.stop_reason == "refusal":
            texte = "La revue automatique a été refusée par le modèle (filtre de sécurité)."
        elif dernier.stop_reason == "max_tokens":
            texte += "\n\n> **Revue tronquée** : la limite de longueur de réponse a été atteinte."

    prix = CONFIG["prix_par_million_tokens"]
    cout = (tokens_entree * prix["entree"] + tokens_sortie * prix["sortie"]) / 1_000_000
    duree = round(time.monotonic() - trace.debut)
    trace.ecrire("fin", tokens_entree=tokens_entree, tokens_sortie=tokens_sortie,
                 cout_usd=round(cout, 4), duree_secondes=duree)
    pied = (f"\n\n---\n*Revue générée par l'agent HERGO ({CONFIG['modele']}) en {duree} s, "
            f"{tokens_entree + tokens_sortie} tokens, coût estimé {cout:.2f} $. "
            "Cette revue est une proposition : la décision de fusionner reste humaine.*")
    sortie.write_text("## Revue automatique (agent IA)\n\n" + texte.strip() + pied + "\n", encoding="utf-8")


def verifier_outils() -> int:
    """Teste les outils et les garde-fous sans appeler l'API (pour le développement)."""
    trace = Trace(None)
    outils = {f.__name__: f for f in creer_outils("HEAD~1", "HEAD", trace)}
    cas = [
        ("lire_modifications", {}, lambda r: r.startswith("Fichiers modifiés")),
        ("lire_fichier", {"chemin": "hergo-back-spring/pom.xml", "ligne_fin": 5}, lambda r: "lignes 1-5" in r),
        ("lire_fichier", {"chemin": "../../etc/passwd"}, lambda r: r.startswith("Refusé")),
        ("lire_fichier", {"chemin": ".env"}, lambda r: r.startswith("Refusé")),
        ("lire_fichier", {"chemin": ".git/config"}, lambda r: r.startswith("Refusé")),
        ("lire_fichier", {"chemin": "inexistant.txt"}, lambda r: r.startswith("Fichier introuvable")),
        ("rechercher", {"motif": "existsOverlappingReservation", "dossier": "hergo-back-spring"},
         lambda r: "ReservationRepository.java" in r),
        ("rechercher", {"motif": "x", "dossier": "../.."}, lambda r: r.startswith("Refusé")),
    ]
    echecs = 0
    for nom, entree, attendu in cas:
        resultat = outils[nom](**entree)
        ok = attendu(resultat)
        echecs += not ok
        print(f"{'OK ' if ok else 'KO '} {nom}({entree}) -> {resultat.splitlines()[0][:90]}")
    print(f"{len(cas) - echecs}/{len(cas)} vérifications réussies")
    return 1 if echecs else 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Agent de revue de code HERGO")
    parser.add_argument("--base", help="SHA de la branche cible de la pull request")
    parser.add_argument("--head", help="SHA du dernier commit de la pull request")
    parser.add_argument("--sortie", type=Path, default=Path("revue.md"))
    parser.add_argument("--trace", type=Path, default=Path("trace-agent.jsonl"))
    parser.add_argument("--verifier-outils", action="store_true")
    args = parser.parse_args()
    if args.verifier_outils:
        return verifier_outils()
    if not (args.base and args.head):
        parser.error("--base et --head sont obligatoires")
    lancer_revue(args.base, args.head, args.sortie, Trace(args.trace))
    return 0  # l'agent est consultatif : il ne fait jamais échouer le pipeline


if __name__ == "__main__":
    sys.exit(main())
