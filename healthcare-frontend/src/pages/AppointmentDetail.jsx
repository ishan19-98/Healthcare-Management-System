import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { cancelAppointment, getAppointment } from '../api/clinic.js';
import { Alert, Avatar, Loading } from '../components/ui.jsx';
import { doctorName, formatMoney, formatTime } from '../format.js';
import { useSession } from '../session.jsx';

export default function AppointmentDetail() {
  const { aid } = useParams();
  const { patient } = useSession();
  const { state } = useLocation();
  const navigate = useNavigate();
  const [appointment, setAppointment] = useState(undefined);
  const [error, setError] = useState('');
  const [confirming, setConfirming] = useState(false);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    getAppointment(aid)
      .then((found) => setAppointment(found?.pid === String(patient.pid) ? found : null))
      .catch((e) => (e.isRejected ? setAppointment(null) : setError(e.message)));
  }, [aid, patient.pid]);

  async function cancel() {
    setBusy(true);
    setError('');
    try {
      await cancelAppointment(appointment.aid, patient.pid);
      navigate('/appointments', { replace: true, state: { cancelled: true } });
    } catch (e) {
      setError(e.message);
      setBusy(false);
    }
  }

  return (
    <div className="narrow">
      <Link to="/appointments" className="back">Back to my appointments</Link>
      <Alert>{error}</Alert>
      {appointment === undefined && !error && <Loading>Loading appointment…</Loading>}
      {appointment === null && (
        <section className="card empty"><h2>You have no appointment with this number</h2></section>
      )}
      {appointment && (
        <>
          {state?.justBooked && <Alert kind="success">Your appointment is booked.</Alert>}
          <section className="card ticket">
            <div className="ticket-head">
              <div><small>Appointment {appointment.aid}</small><h1>{formatTime(appointment.timeslot)}</h1></div>
              <div className="ticket-doctor">
                <Avatar name={appointment.doctorName} />
                <strong>{doctorName(appointment.doctorName)}</strong>
              </div>
            </div>
            <h2>Billing details</h2>
            <dl>
              <div><dt>Patient</dt><dd>{appointment.patientName}</dd></div>
              <div><dt>Patient ID</dt><dd>{appointment.pid}</dd></div>
              <div><dt>Doctor</dt><dd>{doctorName(appointment.doctorName)}</dd></div>
              <div className="total"><dt>Consultation fee</dt><dd>{formatMoney(appointment.amount)}</dd></div>
            </dl>
          </section>
          {confirming ? (
            <section className="card confirm">
              <p><strong>Cancel this appointment?</strong> The time becomes free for other patients.</p>
              <button className="danger" onClick={cancel} disabled={busy}>{busy ? 'Cancelling…' : 'Cancel appointment'}</button>
              <button className="secondary" onClick={() => setConfirming(false)} disabled={busy}>Keep it</button>
            </section>
          ) : (
            <button className="link-danger" onClick={() => setConfirming(true)}>Cancel appointment</button>
          )}
        </>
      )}
    </div>
  );
}
