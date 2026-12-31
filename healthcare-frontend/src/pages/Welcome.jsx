import { useState } from 'react';
import { getPatient, registerPatient } from '../api/clinic.js';
import { Alert, Field, PersonFields, readPerson } from '../components/ui.jsx';
import { useSession } from '../session.jsx';

export default function Welcome() {
  const { signIn, notice } = useSession();
  const [mode, setMode] = useState('new');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setBusy(true);
    setError('');
    try {
      let patient;
      if (mode === 'new') {
        const { name, ...rest } = readPerson(form);
        patient = await registerPatient({ pname: name, ...rest });
      } else {
        patient = await getPatient(Number(form.get('pid')));
      }
      signIn(patient, mode === 'new'); // The home route then redirects to booking.
    } catch (e) {
      setError(mode === 'existing' && e.isRejected ? 'We could not find that patient ID.' : e.message);
      setBusy(false);
    }
  }

  const switchTo = (next) => {
    setMode(next);
    setError('');
  };

  return (
    <div className="welcome">
      <section className="intro">
        <h1>See a doctor at a time that suits you.</h1>
        <p>Choose your doctor, pick a free time, and your appointment is confirmed straight away.</p>
      </section>

      <section className="card">
        <Alert>{error || notice}</Alert>
        <div className="tabs" role="group" aria-label="Are you a new patient?">
          <button type="button" aria-pressed={mode === 'new'} onClick={() => switchTo('new')}>New patient</button>
          <button type="button" aria-pressed={mode === 'existing'} onClick={() => switchTo('existing')}>I have a patient ID</button>
        </div>
        <form key={mode} onSubmit={submit}>
          {mode === 'new' ? (
            <PersonFields namePlaceholder="Asha Verma" />
          ) : (
            <Field label="Patient ID" name="pid" type="number" min="1" max="2147483647" required
              hint="You received this number when you registered." />
          )}
          <button className="primary wide" disabled={busy}>
            {busy ? 'One moment…' : mode === 'new' ? 'Register and continue' : 'Continue'}
          </button>
        </form>
      </section>
    </div>
  );
}
