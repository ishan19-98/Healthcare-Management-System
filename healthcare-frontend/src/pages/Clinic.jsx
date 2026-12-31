import { useEffect, useState } from 'react';
import { addDoctor, listPatients, loadKnownDoctors } from '../api/clinic.js';
import DoctorLookup from '../components/DoctorLookup.jsx';
import { Alert, Avatar, Field, Loading, PersonFields, readPerson } from '../components/ui.jsx';
import { doctorName, formatTime } from '../format.js';

const TIMES = Array.from({ length: 20 }, (_, i) =>
  `${String(9 + Math.floor(i / 2)).padStart(2, '0')}:${i % 2 ? '30' : '00'}`,
);

function AddDoctor({ onAdded }) {
  const [slots, setSlots] = useState([]);
  const [result, setResult] = useState(null);
  const [busy, setBusy] = useState(false);

  const toggle = (time) =>
    setSlots((list) => (list.includes(time) ? list.filter((t) => t !== time) : [...list, time].sort()));

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    if (!slots.length) {
      setResult({ kind: 'error', text: 'Choose at least one consultation time.' });
      return;
    }
    const data = new FormData(form);
    const { name, ...rest } = readPerson(data);
    const doctor = { did: Number(data.get('did')), dname: name, ...rest, slots };
    setBusy(true);
    setResult(null);
    try {
      const synced = await addDoctor(doctor);
      setResult({
        kind: 'success',
        text: synced
          ? `${doctorName(name)} is added and can be booked.`
          : `${doctorName(name)} is saved. Times will be bookable once the appointment service is back.`,
      });
      form.reset();
      setSlots([]);
      onAdded();
    } catch (e) {
      setResult({ kind: 'error', text: e.message });
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="card">
      <h2>Add a doctor</h2>
      <form onSubmit={submit}>
        <Field label="Doctor ID" name="did" type="number" min="1" max="2147483647" required placeholder="101"
          hint="Patients can use this number to find the doctor." />
        <PersonFields namePlaceholder="Meera Nair" />
        <fieldset className="period">
          <legend>Consultation times</legend>
          {TIMES.map((time) => (
            <label key={time} className="slot">
              <input type="checkbox" checked={slots.includes(time)} onChange={() => toggle(time)} />
              <span>{formatTime(time)}</span>
            </label>
          ))}
        </fieldset>
        <Alert kind={result?.kind}>{result?.text}</Alert>
        <button className="primary" disabled={busy}>{busy ? 'Adding…' : 'Add doctor'}</button>
      </form>
    </section>
  );
}

function Doctors({ version }) {
  const [doctors, setDoctors] = useState(null);
  const [error, setError] = useState('');

  const load = () => loadKnownDoctors().then(setDoctors).catch((e) => setError(e.message));
  useEffect(() => { load(); }, [version]);

  return (
    <section className="card">
      <h2>Doctors</h2>
      <Alert>{error}</Alert>
      {!doctors && !error && <Loading />}
      {doctors?.length === 0 && <p className="muted">Doctors you add or find appear here.</p>}
      <ul className="people">
        {doctors?.map((d) => (
          <li key={d.did}>
            <Avatar name={d.dname} />
            <span className="grow"><strong>{doctorName(d.dname)}</strong><small>ID {d.did}</small></span>
            <span className="muted">{d.slotAvailibility?.length ?? 0} free</span>
          </li>
        ))}
      </ul>
      <DoctorLookup onFound={load} />
    </section>
  );
}

function Patients() {
  const [page, setPage] = useState(0);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let current = true;
    setError('');
    listPatients(page)
      .then((r) => current && setResult(r))
      .catch((e) => current && setError(e.message));
    return () => { current = false; };
  }, [page]);

  return (
    <section className="card">
      <h2>Patients</h2>
      <Alert>{error}</Alert>
      {!result && !error && <Loading />}
      {result?.totalElements === 0 && <p className="muted">No patients have registered yet.</p>}
      <ul className="people">
        {result?.content.map((p) => (
          <li key={p.pid}>
            <Avatar name={p.pname} />
            <span className="grow"><strong>{p.pname}</strong><small>ID {p.pid}, age {p.age}</small></span>
            <span className="muted">{p.phoneno}</span>
          </li>
        ))}
      </ul>
      {result?.totalPages > 1 && (
        <div className="pager">
          <button className="secondary" disabled={result.first} onClick={() => setPage(page - 1)}>Previous</button>
          <span>Page {result.number + 1} of {result.totalPages}</span>
          <button className="secondary" disabled={result.last} onClick={() => setPage(page + 1)}>Next</button>
        </div>
      )}
    </section>
  );
}

export default function Clinic() {
  const [version, setVersion] = useState(0);
  return (
    <>
      <header className="page-head"><h1>Clinic desk</h1><p className="muted">Add doctors and see who is registered.</p></header>
      <div className="clinic">
        <AddDoctor onAdded={() => setVersion((v) => v + 1)} />
        <div><Doctors version={version} /><Patients /></div>
      </div>
    </>
  );
}
