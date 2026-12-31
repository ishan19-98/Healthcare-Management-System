import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { getPatient } from './api/clinic.js';
import * as storage from './storage.js';

const SessionContext = createContext(null);
export const useSession = () => useContext(SessionContext);

/** Holds the current patient. This is a choice, not a login: the backend has no authentication. */
export function SessionProvider({ children }) {
  const [patient, setPatient] = useState(null);
  const [loading, setLoading] = useState(() => storage.getPatientId() !== null);
  const [notice, setNotice] = useState('');
  const [justRegistered, setJustRegistered] = useState(false);

  const signIn = useCallback((next, isNew = false) => {
    storage.setPatientId(next.pid);
    setJustRegistered(isNew);
    setPatient(next);
    setNotice('');
  }, []);

  const signOut = useCallback(() => {
    storage.setPatientId(null);
    setPatient(null);
    setNotice('');
  }, []);

  useEffect(() => {
    const pid = storage.getPatientId();
    if (pid === null) return;
    getPatient(pid)
      .then(setPatient)
      .catch((error) => {
        if (error.isRejected) {
          storage.setPatientId(null);
          setNotice('Your patient record is no longer at the clinic. Please register again.');
        } else {
          setNotice(error.message);
        }
      })
      .finally(() => setLoading(false));
  }, []);

  const value = useMemo(
    () => ({ patient, loading, notice, justRegistered, signIn, signOut }),
    [patient, loading, notice, justRegistered, signIn, signOut],
  );
  return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>;
}
