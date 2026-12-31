import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { getAppointment, loadMyAppointments } from '../api/clinic.js';
import { Alert, Avatar, Field, Loading } from '../components/ui.jsx';
import { doctorName, formatMoney, formatTime } from '../format.js';
import { useSession } from '../session.jsx';
import * as storage from '../storage.js';

export default function Appointments() {
  const { patient } = useSession();
  const { state } = useLocation();
  const navigate = useNavigate();
  const [appointments, setAppointments] = useState(null);
  const [error, setError] = useState('');
  const [lookupError, setLookupError] = useState('');

  useEffect(() => {
    loadMyAppointments(patient.pid)
      .then(setAppointments)
      .catch((e) => {
        setAppointments([]);
        setError(e.message);
      });
  }, [patient.pid]);

  async function lookUp(event) {
    event.preventDefault();
    const aid = Number(new FormData(event.currentTarget).get('aid'));
    setLookupError('');
    try {
      const appointment = await getAppointment(aid);
      if (appointment?.pid !== String(patient.pid)) {
        setLookupError(`You have no appointment with number ${aid}.`);
        return;
      }
      storage.rememberAppointment(patient.pid, aid);
      navigate(`/appointments/${aid}`);
    } catch (e) {
      setLookupError(e.message);
    }
  }

  return (
    <>
      <header className="page-head"><h1>My appointments</h1></header>
      {state?.justBooked && (
        <Alert kind="success">Your appointment is booked, but we could not load its number. Ask the clinic for it.</Alert>
      )}
      {state?.cancelled && <Alert kind="success">Your appointment is cancelled.</Alert>}
      <Alert>{error}</Alert>

      {appointments === null && <Loading>Loading appointments…</Loading>}
      {appointments?.length === 0 && !error && (
        <section className="card empty">
          <h2>No appointments here yet</h2>
          <p className="muted">Appointments you book in this browser appear here.</p>
          <Link className="button primary" to="/book">Book an appointment</Link>
        </section>
      )}
      <ul className="rows">
        {appointments?.map((a) => (
          <li key={a.aid}>
            <Link to={`/appointments/${a.aid}`} className="card row">
              <span className="row-time">{formatTime(a.timeslot)}</span>
              <Avatar name={a.doctorName} />
              <span className="grow"><strong>{doctorName(a.doctorName)}</strong><small>Appointment {a.aid}</small></span>
              <span>{formatMoney(a.amount)}</span>
            </Link>
          </li>
        ))}
      </ul>

      <section className="card narrow">
        <form onSubmit={lookUp}>
          <div className="inline-form">
            <Field label="Booked somewhere else? Enter the appointment number" name="aid" type="number" min="1" max="2147483647" required />
            <button className="secondary">Find</button>
          </div>
          <Alert>{lookupError}</Alert>
        </form>
      </section>
    </>
  );
}
