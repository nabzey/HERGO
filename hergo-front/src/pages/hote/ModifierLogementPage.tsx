import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { LayoutGrid, Home, Plus, ClipboardList, Check } from 'lucide-react';
import toast from 'react-hot-toast';
import DashboardLayout from '../../components/DashboardLayout';
import { logementsApi } from '../../core/api/api';
import dStyles from '../../components/DashboardLayout.module.css';
import styles from './LogementFormPage.module.css';

const HOTE_LINKS = [
  { label: 'Tableau de bord', href: '/hote/dashboard', icon: <LayoutGrid size={16} /> },
  { label: 'Mes logements', href: '/hote/mes-logements', icon: <Home size={16} /> },
  { label: 'Ajouter un logement', href: '/hote/ajouter', icon: <Plus size={16} /> },
  { label: 'Réservations reçues', href: '/hote/reservations', icon: <ClipboardList size={16} /> },
];

const AMENITIES = ['Piscine privée', 'Cuisine équipée', 'Climatisation', 'Wi-Fi', 'Parking', 'Terrasse', 'Salle de sport', 'Jacuzzi'];

interface LogementForm {
  titre: string;
  ville: string;
  adresse: string;
  description: string;
  prixJour: string;
  capacite: string;
}

interface ApiLogement {
  titre: string;
  ville: string;
  adresse: string;
  description: string;
  prixJour: number;
  capacite: number;
  statut: string;
  equipements?: { nom: string }[];
}

const ModifierLogementPage = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [form, setForm] = useState<LogementForm | null>(null);
  const [statut, setStatut] = useState('');
  const [amenities, setAmenities] = useState<string[]>([]);
  const [loadError, setLoadError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!id) return;
    const load = async () => {
      try {
        const response = await logementsApi.getById(id) as { logement?: ApiLogement } & ApiLogement;
        const l = response.logement ?? response;
        setForm({
          titre: l.titre,
          ville: l.ville,
          adresse: l.adresse,
          description: l.description,
          prixJour: String(l.prixJour),
          capacite: String(l.capacite),
        });
        setStatut(l.statut);
        setAmenities((l.equipements || []).map((e) => e.nom));
      } catch (err: unknown) {
        setLoadError((err as Error).message || 'Logement introuvable.');
      }
    };
    load();
  }, [id]);

  const update = (field: keyof LogementForm) =>
    (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) =>
      setForm((prev) => (prev ? { ...prev, [field]: e.target.value } : prev));

  const toggleAmenity = (a: string) =>
    setAmenities((prev) => (prev.includes(a) ? prev.filter((x) => x !== a) : [...prev, a]));

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!id || !form) return;
    setSaving(true);
    try {
      await logementsApi.update(id, {
        titre: form.titre,
        ville: form.ville,
        adresse: form.adresse,
        description: form.description,
        prixJour: Number(form.prixJour),
        capacite: Number(form.capacite),
      });
      await logementsApi.manageEquipements(id, amenities);
      toast.success(statut === 'PUBLIE'
        ? 'Modifications enregistrées. L\'annonce repasse en validation.'
        : 'Modifications enregistrées.');
      navigate('/hote/mes-logements');
    } catch (err: unknown) {
      toast.error((err as Error).message || 'Les modifications n\'ont pas pu être enregistrées.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <DashboardLayout links={HOTE_LINKS} role="hote">
      <div className={dStyles.pageHeader}>
        <h1 className={dStyles.pageTitle}>Modifier le Logement</h1>
        <p className={dStyles.pageSubtitle}>
          {form
            ? <>Mettez à jour les informations de : <strong style={{ color: 'var(--color-primary)' }}>{form.titre}</strong></>
            : loadError || 'Chargement…'}
        </p>
      </div>

      {form && (
        <form className={styles.form} onSubmit={handleSubmit}>
          <div className={styles.section}>
            <h2 className={styles.sectionTitle}>Informations générales</h2>
            <div className={styles.field}>
              <label className={styles.label}>Nom du logement</label>
              <input className={styles.input} value={form.titre} onChange={update('titre')} required />
            </div>
            <div className={styles.grid2}>
              <div className={styles.field}>
                <label className={styles.label}>Ville</label>
                <input className={styles.input} value={form.ville} onChange={update('ville')} required />
              </div>
              <div className={styles.field}>
                <label className={styles.label}>Quartier / Adresse</label>
                <input className={styles.input} value={form.adresse} onChange={update('adresse')} required />
              </div>
            </div>
            <div className={styles.field}>
              <label className={styles.label}>Description</label>
              <textarea className={styles.textarea} rows={4} value={form.description} onChange={update('description')} required />
            </div>
          </div>

          <div className={styles.section}>
            <h2 className={styles.sectionTitle}>Tarification</h2>
            <div className={styles.grid2}>
              <div className={styles.field}>
                <label className={styles.label}>Prix par nuit (FCFA)</label>
                <input className={styles.input} type="number" min={1} value={form.prixJour} onChange={update('prixJour')} required />
              </div>
              <div className={styles.field}>
                <label className={styles.label}>Capacité</label>
                <input className={styles.input} type="number" min={1} value={form.capacite} onChange={update('capacite')} required />
              </div>
            </div>
          </div>

          <div className={styles.section}>
            <h2 className={styles.sectionTitle}>Équipements</h2>
            <div className={styles.amenitiesGrid}>
              {AMENITIES.map((a) => (
                <label key={a} className={`${styles.amenityChip} ${amenities.includes(a) ? styles.amenityChipActive : ''}`}>
                  <input type="checkbox" checked={amenities.includes(a)} onChange={() => toggleAmenity(a)} className={styles.hiddenCheck} />
                  {amenities.includes(a) && <Check size={12} />}
                  {a}
                </label>
              ))}
            </div>
          </div>

          <div className={styles.formActions}>
            <button type="button" className={styles.draftBtn} onClick={() => navigate('/hote/mes-logements')}>Annuler</button>
            <button type="submit" className={styles.submitBtn} disabled={saving}>
              {saving ? 'Enregistrement…' : 'Enregistrer les modifications'}
            </button>
          </div>
        </form>
      )}
    </DashboardLayout>
  );
};

export default ModifierLogementPage;
