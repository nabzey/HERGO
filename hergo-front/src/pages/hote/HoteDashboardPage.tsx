import { useState, useEffect } from 'react';
import { LayoutGrid, Home, Plus, ClipboardList, Star, DollarSign, CalendarCheck } from 'lucide-react';
import DashboardLayout from '../../components/DashboardLayout';
import { logementsApi } from '../../core/api/api';
import { useHostReservations } from '../../hooks/useHostReservations';
import styles from './HoteDashboardPage.module.css';
import dStyles from '../../components/DashboardLayout.module.css';

const HOTE_LINKS = [
  { label: 'Tableau de bord', href: '/hote/dashboard', icon: <LayoutGrid size={16} /> },
  { label: 'Mes logements', href: '/hote/mes-logements', icon: <Home size={16} /> },
  { label: 'Ajouter un logement', href: '/hote/ajouter', icon: <Plus size={16} /> },
  { label: 'Réservations reçues', href: '/hote/reservations', icon: <ClipboardList size={16} /> },
];

const HoteDashboardPage = () => {
  const [logements, setLogements] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const { reservations } = useHostReservations();

  useEffect(() => {
    const fetchLogements = async () => {
      try {
        const data = await logementsApi.getMyLogements();
        setLogements(data);
      } catch (err) {
        console.error(err);
      } finally {
        setLoading(false);
      }
    };
    fetchLogements();
  }, []);

  // Montant des séjours confirmés ou terminés (avant commission de la plateforme)
  const totalRevenu = reservations
    .filter((r) => r.status === 'confirmée' || r.status === 'terminée')
    .reduce((acc, r) => acc + r.prixTotal, 0);
  const rated = logements.filter((l) => typeof l.rating === 'number');
  const noteMoyenne = rated.length
    ? (rated.reduce((acc, l) => acc + l.rating, 0) / rated.length).toFixed(1)
    : null;
  const enAttente = reservations.filter((r) => r.status === 'en attente').length;

  const stats = [
    { label: 'Mes logements', value: logements.length, change: `${logements.filter((l) => l.statut === 'PUBLIE').length} publiés`, icon: <Home size={18} /> },
    { label: 'Réservations', value: reservations.length, change: `${enAttente} en attente`, icon: <CalendarCheck size={18} /> },
    { label: 'Revenus (FCFA)', value: totalRevenu.toLocaleString('fr-FR'), change: 'séjours confirmés', icon: <DollarSign size={18} /> },
    { label: 'Note moyenne', value: noteMoyenne ? `${noteMoyenne} ★` : '—', change: `${rated.length} logement(s) noté(s)`, icon: <Star size={18} /> },
  ];

  return (
    <DashboardLayout links={HOTE_LINKS} role="hote">
      <div className={dStyles.pageHeader}>
        <h1 className={dStyles.pageTitle}>Tableau de bord</h1>
        <p className={dStyles.pageSubtitle}>Bienvenue dans votre espace hôte — voici un aperçu de votre activité</p>
      </div>

      {/* Stats */}
      <div className={dStyles.statsGrid}>
        {stats.map((s) => (
          <div key={s.label} className={dStyles.statCard}>
            <div className={dStyles.statIcon}>{s.icon}</div>
            <span className={dStyles.statLabel}>{s.label}</span>
            <span className={dStyles.statValue}>{s.value}</span>
            <span className={dStyles.statChange}>{s.change}</span>
          </div>
        ))}
      </div>

      {/* Recent reservations */}
      {/* ... (keep existing reservations table) ... */}
      <div className={dStyles.tableWrapper}>
        <h2 className={dStyles.tableTitle}>Réservations récentes</h2>
        <table className={dStyles.table}>
          <thead>
            <tr>
              <th>Logement</th>
              <th>Voyageur</th>
              <th>Dates</th>
              <th>Nuits</th>
              <th>Montant</th>
              <th>Statut</th>
            </tr>
          </thead>
          <tbody>
            {reservations.length === 0 && (
              <tr><td colSpan={6}>Aucune réservation reçue pour le moment.</td></tr>
            )}
            {reservations.slice(0, 5).map((r) => (
              <tr key={r.id}>
                <td>
                  <div className={dStyles.avatarRow}>
                    <div className={dStyles.thumbWrapper}><img src={r.image} alt="" className={dStyles.thumb} /></div>
                    <span className={dStyles.avatarName}>{r.villaName}</span>
                  </div>
                </td>
                <td>
                  <div className={dStyles.avatarRow}>
                    <img src={r.avatar} alt={r.voyageur} className={dStyles.avatarSmall} />
                    {r.voyageur}
                  </div>
                </td>
                <td>{r.dateArrivee} → {r.dateDepart}</td>
                <td>{r.nuits}</td>
                <td style={{ color: 'var(--color-primary)', fontWeight: 700 }}>{r.montant}</td>
                <td>
                  <span className={`${dStyles.badge} ${r.status === 'confirmée' || r.status === 'terminée' ? dStyles.badgeGreen : r.status === 'en attente' ? dStyles.badgeYellow : dStyles.badgeRed}`}>
                    {r.status}
                  </span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* My villas quick view */}
      <div className={dStyles.tableWrapper}>
        <h2 className={dStyles.tableTitle}>Mes villas</h2>
        <div className={styles.villaGrid}>
          {loading ? (
            <p>Chargement...</p>
          ) : logements.length === 0 ? (
            <p>Aucune villa enregistrée.</p>
          ) : (
            logements.map((v) => (
              <div key={v.id} className={styles.villaCard}>
                <div className={styles.villaImg}><img src={v.image || '/vite.svg'} alt={v.titre} /></div>
                <div className={styles.villaInfo}>
                  <p className={styles.villaName}>{v.titre}</p>
                  <p className={styles.villaLocation}>{v.ville}</p>
                  <div className={styles.villaBottom}>
                    <span style={{ color: 'var(--color-primary)', fontWeight: 700, fontSize: '0.8rem' }}>{Number(v.prixJour).toLocaleString('fr-FR')} FCFA</span>
                    <span className={`${dStyles.badge} ${
                      v.statut === 'PUBLIE' ? dStyles.badgeGreen : 
                      v.statut === 'EN_ATTENTE' ? dStyles.badgeYellow : 
                      dStyles.badgeGray
                    }`}>
                      {v.statut === 'PUBLIE' ? 'publié' : v.statut === 'EN_ATTENTE' ? 'en attente' : 'brouillon'}
                    </span>
                  </div>
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </DashboardLayout>
  );
};

export default HoteDashboardPage;
