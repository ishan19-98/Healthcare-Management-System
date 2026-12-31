import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { bookAppointment, CONSULTATION_FEE, getFreeSlots, loadKnownDoctors } from '../api/clinic.js';
import DoctorLookup from '../components/DoctorLookup.jsx';
import { Alert, Avatar, Loading } from '../components/ui.jsx';
import { doctorName, formatMoney, formatTime } from '../format.js';
import { useSession } from '../session.jsx';

const PERIODS = [
  ['Morning', (time) => time < '12:00'],
  ['Afternoon', (time) => time >= '12:00' && time < '17:00'],
  ['Evening', (time) => time >= '17:00'],
];

export default function Book() {
  const { patient, justRegistered } = useSession();
  const navigate = useNavigate();
  const [doctors, setDoctors] = useState(null);
  const [doctor, setDoctor] = useState(null);
  const [slots, setSlots] = useState(null);
  const [timeslot, setTimeslot] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const latestDoctor = useRef(null);

  useEffect(() => {
    loadKnownDoctors()
      .then(setDoctors)
      .catch((e) => {
        setDoctors([]);
        setError(e.message);
      });
  }, []);

  const loadSlots = useCallback(async (did) => {
    latestDoctor.current = did;
    setSlots(null);
    setTimeslot('');
    try {
      const free = await getFreeSlots(did);
      if (latestDoctor.current === did) setSlots(free);
    } catch (e) {
      if (latestDoctor.current !== did) return;
      setSlots([]);
      setError(e.message);
    }
  }, []);

  function choose(next) {
    setDoctor(next);
    setError('');
    loadSlots(next.did);
  }

  function addFound(found) {
    setDoctors((list) => [...(list ?? []).filter((d) => d.did !== found.did), found]);
    choose(found);
  }

  async function confirm() {
    setBusy(true);
    setError('');
    try {
      const appointment = await bookAppointment({ pid: patient.pid, did: doctor.did, timeslot });
      navigate(appointment ? `/appointments/${appointment.aid}` : '/appointments', {
        state: { justBooked: true },
      });
    } catch (e) {
      setBusy(false);
      // The slot may have just been taken, so show the current times.
      await loadSlots(doctor.did);
      setError(e.message);
    }
  }

  return (
    <>
      <header className="page-head">
        <h1>Book an appointment</h1>
        {justRegistered && (
          <Alert kind="success">
            You’re registered. Your patient ID is <strong>{patient.pid}</strong>. Keep it to sign in again.
          </Alert>
        )}
      </header>
      <Alert>{error}</Alert>

      <div className="booking">
        <div>
          <section className="card">
            <h2>Choose a doctor</h2>
            {doctors === null && <Loading>Loading doctors…</Loading>}
            {doctors?.length === 0 && (
              <p className="muted">
                No doctors are saved in this browser yet. Find one by ID, or <Link to="/clinic">add a doctor</Link>.
              </p>
            )}
            <div className="doctor-list" role="radiogroup" aria-label="Doctor">
              {doctors?.map((d) => (
                <label key={d.did} className="doctor">
                  <input type="radio" name="doctor" checked={doctor?.did === d.did} onChange={() => choose(d)} disabled={busy} />
                  <Avatar name={d.dname} />
                  <span><strong>{doctorName(d.dname)}</strong><small>Doctor ID {d.did}</small></span>
                </label>
              ))}
            </div>
            <DoctorLookup onFound={addFound} />
          </section>

          {doctor && (
            <section className="card">
              <h2>Choose a time</h2>
              {slots === null && <Loading>Checking free times…</Loading>}
              {slots?.length === 0 && (
                <p className="muted">{doctorName(doctor.dname)} has no free times. Try another doctor.</p>
              )}
              {slots?.length > 0 &&
                PERIODS.map(([name, matches]) => {
                  const times = slots.filter(matches);
                  if (!times.length) return null;
                  return (
                    <fieldset key={name} className="period">
                      <legend>{name}</legend>
                      {times.map((time) => (
                        <label key={time} className="slot">
                          <input type="radio" name="slot" checked={timeslot === time} onChange={() => setTimeslot(time)} disabled={busy} />
                          <span>{formatTime(time)}</span>
                        </label>
                      ))}
                    </fieldset>
                  );
                })}
            </section>
          )}
        </div>

        <aside className="card summary">
          <h2>Your appointment</h2>
          <dl>
            <div><dt>Patient</dt><dd>{patient.pname}</dd></div>
            <div><dt>Doctor</dt><dd>{doctor ? doctorName(doctor.dname) : 'Not chosen'}</dd></div>
            <div><dt>Time</dt><dd>{timeslot ? formatTime(timeslot) : 'Not chosen'}</dd></div>
            <div className="total"><dt>Consultation fee</dt><dd>{formatMoney(CONSULTATION_FEE)}</dd></div>
          </dl>
          <button className="primary wide" disabled={!doctor || !timeslot || busy} onClick={confirm}>
            {busy ? 'Booking…' : 'Book appointment'}
          </button>
          <p className="muted small">Bookings are by time only. Confirm the day with the clinic.</p>
        </aside>
      </div>
    </>
  );
}
