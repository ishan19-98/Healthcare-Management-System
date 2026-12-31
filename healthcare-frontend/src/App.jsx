import { Navigate, NavLink, Outlet, Route, Routes } from 'react-router-dom';
import { Loading } from './components/ui.jsx';
import AppointmentDetail from './pages/AppointmentDetail.jsx';
import Appointments from './pages/Appointments.jsx';
import Book from './pages/Book.jsx';
import Clinic from './pages/Clinic.jsx';
import Welcome from './pages/Welcome.jsx';
import { useSession } from './session.jsx';

function Layout() {
  const { patient, signOut } = useSession();
  return (
    <>
      <header className="topbar">
        <NavLink to="/" className="brand"><img src="/favicon.svg" alt="" width="30" height="30" />Healthcare Clinic</NavLink>
        <nav aria-label="Main">
          {patient && <NavLink to="/book">Book</NavLink>}
          {patient && <NavLink to="/appointments">My appointments</NavLink>}
          <NavLink to="/clinic">Clinic desk</NavLink>
        </nav>
        {patient && (
          <div className="who">
            <span>{patient.pname} <small>ID {patient.pid}</small></span>
            <button className="secondary" onClick={signOut}>Switch patient</button>
          </div>
        )}
      </header>
      <main><Outlet /></main>
    </>
  );
}

function PatientOnly() {
  const { patient, loading } = useSession();
  if (loading) return <Loading />;
  // The key gives each patient a fresh page.
  return patient ? <Outlet key={patient.pid} /> : <Navigate to="/" replace />;
}

function Home() {
  const { patient, loading } = useSession();
  if (loading) return <Loading />;
  return patient ? <Navigate to="/book" replace /> : <Welcome />;
}

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Home />} />
        <Route element={<PatientOnly />}>
          <Route path="book" element={<Book />} />
          <Route path="appointments" element={<Appointments />} />
          <Route path="appointments/:aid" element={<AppointmentDetail />} />
        </Route>
        <Route path="clinic" element={<Clinic />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}
