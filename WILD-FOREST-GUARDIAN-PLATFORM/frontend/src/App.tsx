import { Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './auth';
import { Layout } from './ui';
import { LoginPage } from './pages/LoginPage';
import { DashboardPage } from './pages/DashboardPage';
import { MapPage } from './pages/MapPage';
import { SatellitePage } from './pages/SatellitePage';
import { BiodiversityPage } from './pages/BiodiversityPage';
import { FirePage } from './pages/FirePage';
import { EcologyPage } from './pages/EcologyPage';
import { RestorationPage } from './pages/RestorationPage';
import { IncidentsPage } from './pages/IncidentsPage';
import { AuditPageView, UsersPage } from './pages/AdminPages';

function Guard({children}:{children:React.ReactNode}) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  return <>{children}</>;
}
function RoleGuard({roles, children}:{roles:string[]; children:React.ReactNode}) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (!roles.includes(user.role)) return <Navigate to="/" replace />;
  return <>{children}</>;
}

export default function App() {
  return <AuthProvider>
    <Routes>
      <Route path="/login" element={<LoginPage/>} />
      <Route path="/" element={<Guard><Layout/></Guard>}>
        <Route index element={<DashboardPage/>} />
        <Route path="map" element={<MapPage/>} />
        <Route path="satellite" element={<SatellitePage/>} />
        <Route path="biodiversity" element={<BiodiversityPage/>} />
        <Route path="fire" element={<FirePage/>} />
        <Route path="ecology" element={<EcologyPage/>} />
        <Route path="restoration" element={<RestorationPage/>} />
        <Route path="incidents" element={<IncidentsPage/>} />
        <Route path="audit" element={<RoleGuard roles={['ADMIN','AUDITOR']}><AuditPageView/></RoleGuard>} />
        <Route path="users" element={<RoleGuard roles={['ADMIN']}><UsersPage/></RoleGuard>} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  </AuthProvider>;
}
