import { useId } from 'react';
import { initials } from '../format.js';

export function Field({ label, hint, ...input }) {
  const id = useId();
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input id={id} aria-describedby={hint ? `${id}-hint` : undefined} {...input} />
      {hint && <small id={`${id}-hint`}>{hint}</small>}
    </div>
  );
}

/** Name, age and phone, shared by the patient and doctor forms. */
export function PersonFields({ namePlaceholder }) {
  return (
    <>
      <Field label="Full name" name="name" required maxLength={100} pattern=".*\S.*"
        placeholder={namePlaceholder} autoComplete="off" />
      <div className="field-row">
        <Field label="Age" name="age" type="number" min="1" max="120" required />
        <Field label="Phone number" name="phone" type="tel" inputMode="numeric" required
          pattern="[1-9][0-9]{6,14}" title="7 to 15 digits, without spaces or a leading zero"
          placeholder="9876543210" />
      </div>
    </>
  );
}

export const readPerson = (form) => ({
  name: form.get('name').trim(),
  age: Number(form.get('age')),
  phoneno: Number(form.get('phone')),
});

export function Alert({ kind = 'error', children }) {
  if (!children) return null;
  return (
    <div className={`alert ${kind}`} role={kind === 'error' ? 'alert' : 'status'}>
      {children}
    </div>
  );
}

export const Avatar = ({ name }) => (
  <span className="avatar" aria-hidden="true">{initials(name)}</span>
);

export const Loading = ({ children = 'Loading…' }) => (
  <p className="loading" role="status">{children}</p>
);
