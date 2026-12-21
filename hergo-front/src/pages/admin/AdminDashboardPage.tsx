import { useEffect, useMemo, useState } from 'react';
import { LayoutGrid, Users, Home, ShieldCheck, BarChart2, TrendingUp, UserCheck, ClipboardList, DollarSign } from 'lucide-react';
import DashboardLayout from '../../components/DashboardLayout';
import { adminApi } from '../../core/api/api';
import dStyles from '../../components/DashboardLayout.module.css';
import styles from './AdminDashboardPage.module.css';

export const ADMIN_LINKS = [
  { label: 'Dashboard', href: '/admin/dashboard', icon: <LayoutGrid size={16} /> },
  { label: 'Utilisateurs', href: '/admin/utilisateurs', icon: <Users size={16} /> },
  { label: 'Logements', href: '/admin/logements', icon: <Home size={16} /> },
  { label: 'Validation', href: '/admin/validation', icon: <ShieldCheck size={16} /> },
  { label: 'Statistiques', href: '/admin/statistiques', icon: <BarChart2 size={16} /> },
];

interface Statistics {
  userCount: number;
  logementCount: number;
  reservationCount: number;
  pendingLogementCount: number;
  monthlyReservations: { month: string; count: number }[];
  monthlyRevenues: { month: string; total: number }[];
  userByRole: { role: string; count: number }[];
}

interface ApiUser {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  role: 'VOYAGEUR' | 'HOTE' | 'ADMIN';
  status: 'ACTIF' | 'SUSPENDU' | 'BANNI';
  avatar: string | null;
  createdAt: string;
}

const MONTHS = ['janv.', 'févr.', 'mars', 'avr.', 'mai', 'juin', 'juil.', 'août', 'sept.', 'oct.', 'nov.', 'déc.'];
const monthLabel = (yyyyMm: string) => {
  const [y, m] = yyyyMm.split('-');
  return `${MONTHS[Number(m) - 1]} ${y}`;
};

const AdminDashboardPage = () => {
  const [stats, setStats] = useState<Statistics | null>(null);
  const [currentUsers, setCurrentUsers] = useState<ApiUser[]>([]);
  const [error, setError] = useState('');

  useEffect(() => {
    const load = async () => {
      try {
        const [statsResponse, users] = await Promise.all([
          adminApi.getStatistics() as Promise<{ statistics: Statistics }>,
          adminApi.getAllUsers() as Promise<ApiUser[]>,
        ]);
        setStats(statsResponse.statistics);
        setCurrentUsers([...users].sort((a, b) => b.createdAt.localeCompare(a.createdAt)));
      } catch (err: unknown) {
        setError((err as Error).message || 'Impossible de charger le tableau de bord.');
      }
    };
    load();
  }, []);

  const roleCounts = useMemo(() => {
    const count = (role: string) => stats?.userByRole.find((r) => r.role === role)?.count ?? 0;
    return { voyageurs: count('VOYAGEUR'), hotes: count('HOTE'), admins: count('ADMIN') };
  }, [stats]);

  // Les 6 derniers mois renvoyés par l'API, du plus ancien au plus récent
  const monthlyReservations = [...(stats?.monthlyReservations ?? [])].reverse();
  const maxReservations = Math.max(1, ...monthlyReservations.map((m) => m.count));

  const statCards = [
    { label: 'Utilisateurs', value: stats?.userCount ?? '—', change: `${roleCounts.hotes} hôtes`, icon: <Users size={18} /> },
    { label: 'Logements', value: stats?.logementCount ?? '—', change: 'toutes annonces', icon: <Home size={18} /> },
    { label: 'Réservations', value: stats?.reservationCount ?? '—', change: 'tous statuts', icon: <ClipboardList size={18} /> },
    { label: 'En attente', value: stats?.pendingLogementCount ?? '—', change: 'À valider', icon: <ShieldCheck size={18} /> },
  ];

  return (
    <DashboardLayout 
      links={ADMIN_LINKS} 
      role="admin"
    >
      <div className={dStyles.pageHeader}>
        <h1 className={dStyles.pageTitle}>Dashboard Admin</h1>
        <p className={dStyles.pageSubtitle}>Vue d'ensemble de la plateforme HERGO</p>
        {error && <p className={dStyles.pageSubtitle} style={{ color: 'var(--color-error, #e57373)' }}>{error}</p>}
      </div>

      <div className={dStyles.statsGrid}>
        {statCards.map((s) => (
          <div key={s.label} className={dStyles.statCard}>
            <div className={dStyles.statIcon}>{s.icon}</div>
            <span className={dStyles.statLabel}>{s.label}</span>
            <span className={dStyles.statValue}>{s.value}</span>
            <span className={dStyles.statChange}>{s.change}</span>
          </div>
        ))}
      </div>

      {/* Quick charts */}
      <div className={styles.chartsRow}>
        <div className={styles.chartCard}>
          <h3 className={styles.chartTitle}><TrendingUp size={16} /> Réservations (6 derniers mois)</h3>
          <div className={styles.miniBarChart}>
            {monthlyReservations.length === 0 && <span className={styles.barLabel}>Aucune réservation</span>}
            {monthlyReservations.map((m) => (
              <div key={m.month} className={styles.barGroup} title={`${m.count} réservation(s)`}>
                <div className={styles.bar} style={{ height: `${(m.count / maxReservations) * 100}%` }} />
                <span className={styles.barLabel}>{monthLabel(m.month).slice(0, 4)}</span>
              </div>
            ))}
          </div>
        </div>

        <div className={styles.chartCard}>
          <h3 className={styles.chartTitle}><UserCheck size={16} /> Répartition des utilisateurs</h3>
          <div className={styles.pieSection}>
            {[
              { label: 'Voyageurs', count: roleCounts.voyageurs, color: 'var(--color-primary)' },
              { label: 'Hôtes', count: roleCounts.hotes, color: '#b08aee' },
              { label: 'Admins', count: roleCounts.admins, color: '#7ec88a' },
            ].map(({ label, count, color }) => (
              <div key={label} className={styles.pieRow}>
                <div className={styles.pieDot} style={{ background: color }} />
                <span className={styles.pieLabel}>{label}</span>
                <div className={styles.pieBar}>
                  <div className={styles.pieBarFill} style={{ width: `${(count / Math.max(stats?.userCount || 1, 1)) * 100}%`, background: color }} />
                </div>
                <span className={styles.pieCount}>{count}</span>
              </div>
            ))}
          </div>
        </div>

        <div className={styles.chartCard}>
          <h3 className={styles.chartTitle}><DollarSign size={16} /> Volume réservé par mois (FCFA)</h3>
          <div className={styles.revenueList}>
            {(stats?.monthlyRevenues ?? []).length === 0 && <span className={styles.revMois}>Aucun revenu enregistré</span>}
            {(stats?.monthlyRevenues ?? []).slice(0, 3).map(({ month, total }) => (
              <div key={month} className={styles.revenueRow}>
                <span className={styles.revMois}>{monthLabel(month)}</span>
                <span className={styles.revVal}>{total.toLocaleString('fr-FR')} FCFA</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Recent users */}
      <div className={dStyles.tableWrapper}>
        <h2 className={dStyles.tableTitle}>Derniers utilisateurs</h2>
        <table className={dStyles.table}>
          <thead>
            <tr><th>Utilisateur</th><th>Rôle</th><th>Date inscription</th><th>Statut</th></tr>
          </thead>
          <tbody>
            {currentUsers
              .filter(u => u.role !== 'ADMIN')
              .slice(0, 4)
              .map((u) => (
              <tr key={u.id} style={{ cursor: 'pointer' }} onClick={() => window.location.href = '/admin/utilisateurs'}>
                <td>
                  <div className={dStyles.avatarRow}>
                    <img src={u.avatar || `https://i.pravatar.cc/40?u=${u.email}`} alt={`${u.firstName} ${u.lastName}`} className={dStyles.avatarSmall} />
                    <div>
                      <div className={dStyles.avatarName}>{`${u.firstName} ${u.lastName}`.trim()}</div>
                      <div style={{ fontSize: '0.72rem', color: 'var(--color-text-gray)' }}>{u.email}</div>
                    </div>
                  </div>
                </td>
                <td><span className={`${dStyles.badge} ${u.role === 'ADMIN' ? dStyles.badgeGray : u.role === 'HOTE' ? dStyles.badgeYellow : dStyles.badgeGreen}`}>{u.role === 'ADMIN' ? 'Admin' : u.role === 'HOTE' ? 'Hôte' : 'Voyageur'}</span></td>
                <td>{new Date(u.createdAt).toLocaleDateString('fr-FR')}</td>
                <td><span className={`${dStyles.badge} ${u.status === 'ACTIF' ? dStyles.badgeGreen : u.status === 'SUSPENDU' ? dStyles.badgeRed : dStyles.badgeGray}`}>{u.status === 'ACTIF' ? 'actif' : u.status === 'SUSPENDU' ? 'suspendu' : 'banni'}</span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </DashboardLayout>
  );
};

export default AdminDashboardPage;
