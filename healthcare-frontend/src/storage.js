// What this browser remembers between visits. Only IDs are kept; details always
// come from the backend.
const KEY = 'healthcare-frontend';

function read() {
  try {
    return JSON.parse(localStorage.getItem(KEY)) ?? {};
  } catch {
    return {};
  }
}

function update(change) {
  localStorage.setItem(KEY, JSON.stringify({ ...read(), ...change }));
}

const add = (list, id) => [...new Set([...list, id])].sort((a, b) => a - b);

export const getPatientId = () => read().patientId ?? null;
export const setPatientId = (patientId) => update({ patientId });

export const getDoctorIds = () => read().doctorIds ?? [];
export const rememberDoctor = (did) => update({ doctorIds: add(getDoctorIds(), did) });
export const forgetDoctor = (did) =>
  update({ doctorIds: getDoctorIds().filter((id) => id !== did) });

export const getAppointmentIds = (pid) => read().appointmentIds?.[pid] ?? [];
const setAppointmentIds = (pid, ids) =>
  update({ appointmentIds: { ...read().appointmentIds, [pid]: ids } });

export function rememberAppointment(pid, aid) {
  setAppointmentIds(pid, add(getAppointmentIds(pid), aid));
}
export const forgetAppointment = (pid, aid) =>
  setAppointmentIds(pid, getAppointmentIds(pid).filter((id) => id !== aid));

export const getLastAppointmentId = () =>
  Math.max(0, ...Object.values(read().appointmentIds ?? {}).flat());
