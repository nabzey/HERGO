import { useEffect, useState } from 'react';
import { LayoutGrid, Users, Home, ShieldCheck, BarChart2, CheckCircle, XCircle, Eye } from 'lucide-react';
import toast from 'react-hot-toast';
import { useAuth } from '../../hooks/useAuth';
import { adminApi } from '../../core/api/api';
import DashboardLayout from '../../components/DashboardLayout';
import Modal from '../../components/Modal';
import dStyles from '../../components/DashboardLayout.module.css';
import styles from './ValidationLogementsPage.module.css';

const ADMIN_LINKS = [
  { label: 'Dashboard', href: '/admin/dashboard', icon: <LayoutGrid size={16} /> },
  { label: 'Utilisateurs', href: '/admin/utilisateurs', icon: <Users size={16} /> },
  { label: 'Logements', href: '/admin/logements', icon: <Home size={16} /> },
  { label: 'Validation', href: '/admin/validation', icon: <ShieldCheck size={16} /> },
  { label: 'Statistiques', href: '/admin/statistiques', icon: <BarChart2 size={16} /> },
];

const PLACEHOLDER_IMAGE = 'https://picsum.photos/seed/hergo-placeholder/800/600';

interface PendingLogement {
  id: number;
  titre: string;
  description: string;
  prixJour: number;
  capacite: number;
  adresse: string;
  ville: string;
  statut: string;
  createdAt: string;
  proprietaire?: { firstName: string; lastName: string };
  images?: { url: string }[];
  equipements?: { nom: string }[];
}

const formatPrice = (value: number) => `${value.toLocaleString('fr-FR')} FCFA`;

const ValidationLogementsPage = () => {
  const { user: currentUser } = useAuth();
  const [pending, setPending] = useState<PendingLogement[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [processing, setProcessing] = useState<number | null>(null);
  const [selectedLogement, setSelectedLogement] = useState<PendingLogement | null>(null);

  useEffect(() => {
    const fetchPending = async () => {
      try {
        const logements = await adminApi.getAllLogements() as PendingLogement[];
        setPending(logements.filter((l) => l.statut === 'EN_ATTENTE'));
      } catch (err: unknown) {
        setError((err as Error).message || 'Impossible de charger les logements en attente.');
      } finally {
        setLoading(false);
      }
    };
    fetchPending();
  }, []);

  const decide = async (logement: PendingLogement, statut: 'PUBLIE' | 'REJETE') => {
    setProcessing(logement.id);
    try {
      await adminApi.updateLogementStatus(logement.id, { statut });
      setPending((prev) => prev.filter((l) => l.id !== logement.id));
      setSelectedLogement(null);
      toast.success(statut === 'PUBLIE' ? `« ${logement.titre} » est publié.` : `« ${logement.titre} » a été refusé.`);
    } catch (err: unknown) {
      toast.error((err as Error).message || 'La décision n\'a pas pu être enregistrée.');
    } finally {
      setProcessing(null);
    }
  };

  const hostName = (l: PendingLogement) =>
    l.proprietaire ? `${l.proprietaire.firstName} ${l.proprietaire.lastName}`.trim() : '—';
  const firstImage = (l: PendingLogement) => l.images?.[0]?.url || PLACEHOLDER_IMAGE;

  const currentAdminName = currentUser ? `${currentUser.firstName} ${currentUser.lastName}` : 'Administrateur';
  const currentAdminAvatar = currentUser?.avatar || undefined;

  return (
    <DashboardLayout
      links={ADMIN_LINKS}
      role="admin"
      userName={currentAdminName}
      userAvatar={currentAdminAvatar}
    >
      <div className={dStyles.pageHeader}>
        <h1 className={dStyles.pageTitle}>Validation des Logements</h1>
        <p className={dStyles.pageSubtitle}>
          {loading ? 'Chargement…' : `${pending.length} logement(s) en attente de validation`}
        </p>
      </div>

      {error && <p className={dStyles.pageSubtitle} style={{ color: 'var(--color-error, #e57373)' }}>{error}</p>}

      <div className={styles.list}>
        {!loading && !error && pending.length === 0 && (
          <div className={styles.empty}>
            <ShieldCheck size={48} style={{ color: 'var(--color-primary)', margin: '0 auto 1rem' }} />
            <p>Tous les logements ont été traités.</p>
          </div>
        )}
        {pending.map((l) => (
          <div key={l.id} className={styles.card}>
            <div className={styles.cardImg}>
              <img src={firstImage(l)} alt={l.titre} className={styles.img} />
            </div>
            <div className={styles.cardBody}>
              <div className={styles.badgeRow}>
                <span className={`${dStyles.badge} ${dStyles.badgeYellow}`}>En attente</span>
                <span className={`${dStyles.badge} ${dStyles.badgeGray}`}>{l.capacite} pers.</span>
              </div>
              <h3 className={styles.name}>{l.titre}</h3>
              <p className={styles.meta}>Hôte : <strong>{hostName(l)}</strong> · {l.ville}</p>
              <p className={styles.price}>{formatPrice(l.prixJour)} / nuit</p>
              <p className={styles.submitDate}>Soumis le {new Date(l.createdAt).toLocaleDateString('fr-FR')}</p>
            </div>
            <div className={styles.actions}>
              <button className={styles.viewBtn} onClick={() => setSelectedLogement(l)}><Eye size={15} /> Voir détails</button>
              <button className={styles.approveBtn} disabled={processing === l.id} onClick={() => decide(l, 'PUBLIE')}>
                <CheckCircle size={15} /> Approuver
              </button>
              <button className={styles.rejectBtn} disabled={processing === l.id} onClick={() => decide(l, 'REJETE')}>
                <XCircle size={15} /> Rejeter
              </button>
            </div>
          </div>
        ))}
      </div>

      <Modal
        isOpen={!!selectedLogement}
        onClose={() => setSelectedLogement(null)}
        title="Détails du logement"
        size="large"
      >
        {selectedLogement && (
          <div className={styles.logementDetail}>
            <div className={styles.detailGrid}>
              <div className={styles.imageCol}>
                <img src={firstImage(selectedLogement)} alt={selectedLogement.titre} className={styles.largeImg} />
                <div className={styles.thumbnails}>
                  {(selectedLogement.images || []).slice(1, 3).map((img) => (
                    <img key={img.url} src={img.url} alt="" className={styles.thumb} />
                  ))}
                  {(selectedLogement.images?.length || 0) > 3 && (
                    <div className={styles.thumbPlaceholder}>+{(selectedLogement.images?.length || 0) - 3} photos</div>
                  )}
                </div>
              </div>

              <div className={styles.infoCol}>
                <div className={styles.detailBadgeRow}>
                  <span className={`${dStyles.badge} ${dStyles.badgeYellow}`}>En attente de validation</span>
                  <span className={`${dStyles.badge} ${dStyles.badgeGray}`}>{selectedLogement.capacite} pers.</span>
                </div>
                <h2 className={styles.detailTitle}>{selectedLogement.titre}</h2>
                <p className={styles.detailLocation}><strong>Localisation :</strong> {selectedLogement.adresse}, {selectedLogement.ville}</p>
                <p className={styles.detailHote}><strong>Hôte :</strong> {hostName(selectedLogement)}</p>
                <p className={styles.detailPrice}><strong>Prix :</strong> {formatPrice(selectedLogement.prixJour)} / nuit</p>

                <div className={styles.description}>
                  <h4 className={styles.subTitle}>Description</h4>
                  <p>{selectedLogement.description}</p>
                </div>

                <div className={styles.equipments}>
                  <h4 className={styles.subTitle}>Équipements</h4>
                  <div className={styles.equipGrid}>
                    {(selectedLogement.equipements || []).length === 0
                      ? <span>Aucun équipement renseigné</span>
                      : selectedLogement.equipements!.map((e) => <span key={e.nom}>{e.nom}</span>)}
                  </div>
                </div>

                <div className={styles.detailFooterActions}>
                  <button className={styles.modalApproveBtn} disabled={processing === selectedLogement.id}
                    onClick={() => decide(selectedLogement, 'PUBLIE')}>
                    Approuver le logement
                  </button>
                  <button className={styles.modalRejectBtn} disabled={processing === selectedLogement.id}
                    onClick={() => decide(selectedLogement, 'REJETE')}>
                    Rejeter
                  </button>
                </div>
              </div>
            </div>
          </div>
        )}
      </Modal>
    </DashboardLayout>
  );
};

export default ValidationLogementsPage;
