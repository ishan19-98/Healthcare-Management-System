import { useState } from 'react';
import { findDoctor } from '../api/clinic.js';
import * as storage from '../storage.js';
import { Alert, Field } from './ui.jsx';

export default function DoctorLookup({ onFound }) {
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const did = Number(new FormData(form).get('did'));
    setBusy(true);
    setError('');
    try {
      const doctor = await findDoctor(did);
      if (doctor) {
        storage.rememberDoctor(did);
        form.reset();
        onFound(doctor);
      } else {
        setError(`There is no doctor with ID ${did}.`);
      }
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <form onSubmit={submit}>
      <div className="inline-form">
        <Field label="Find a doctor by ID" name="did" type="number" min="1" max="2147483647" required placeholder="101" />
        <button className="secondary" disabled={busy}>{busy ? 'Finding…' : 'Find doctor'}</button>
      </div>
      <Alert>{error}</Alert>
    </form>
  );
}
