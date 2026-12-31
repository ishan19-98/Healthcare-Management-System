import { request, ApiError } from './client.js';
import * as storage from '../storage.js';

export const CONSULTATION_FEE = Number(import.meta.env.VITE_CONSULTATION_FEE) || 500;

/* Patients */

export const getPatient = (pid) => request(`/patients/${pid}`);

export const listPatients = (page = 0, size = 8) =>
  request(`/patients?page=${page}&size=${size}&sortBy=pid&direction=asc`);

/** The backend expects the caller to choose the ID, so use the next free number. */
export async function registerPatient(details) {
  for (let attempt = 0; ; attempt++) {
    const newest = await request('/patients?page=0&size=1&sortBy=pid&direction=desc');
    const patient = { ...details, pid: (newest.content[0]?.pid ?? 0) + 1 };
    try {
      await request('/patients', { method: 'POST', body: patient });
      return patient;
    } catch (error) {
      // Someone else took that number in the meantime.
      if (error.status !== 409 || attempt >= 2) throw error;
    }
  }
}

/* Doctors */

export const getDoctor = (did) => request(`/doctors/${did}`);

/** Resolves to null when there is no such doctor. */
export async function findDoctor(did) {
  try {
    return await getDoctor(did);
  } catch (error) {
    if (error.isRejected) return null;
    throw error;
  }
}

/**
 * There is no "list doctors" endpoint. The browser remembers the IDs it has seen
 * and loads each one, forgetting any the backend no longer has.
 */
export async function loadKnownDoctors() {
  const doctors = await Promise.all(
    storage.getDoctorIds().map(async (did) => {
      const doctor = await findDoctor(did);
      if (!doctor) storage.forgetDoctor(did);
      return doctor;
    }),
  );
  return doctors.filter(Boolean);
}

/** Returns true if the appointment service has the slots, false if they will sync later. */
export async function addDoctor(doctor) {
  // Must be checked here: posting an existing ID makes the backend overwrite that doctor.
  if (await findDoctor(doctor.did)) {
    throw new ApiError(`Doctor ID ${doctor.did} is already in use. Choose another ID.`, 409);
  }
  const { slots, ...details } = doctor;
  const message = await request('/doctors', {
    method: 'POST',
    body: { ...details, slotAvailibility: slots }, // spelling used by the backend
  });
  storage.rememberDoctor(doctor.did);
  return !String(message).includes('stored locally');
}

/** Free times as sorted "HH:mm" strings. */
export async function getFreeSlots(did) {
  const times = await request(`/doctors/schedule/${did}`);
  return times.map((time) => time.slice(0, 5)).sort();
}

/* Appointments */

/** Resolves to null when there is no such appointment. */
export const getAppointment = (aid) => request(`/appointments/${aid}`);

export async function cancelAppointment(aid, pid) {
  await request(`/appointments/${aid}`, { method: 'DELETE' });
  storage.forgetAppointment(pid, aid);
}

export async function loadMyAppointments(pid) {
  const found = await Promise.all(storage.getAppointmentIds(pid).map(getAppointment));
  return found
    .filter((appointment) => appointment?.pid === String(pid))
    .sort((a, b) => a.timeslot.localeCompare(b.timeslot));
}

/**
 * Books a slot. Resolves to the appointment, or to null if it was booked but its
 * number could not be found.
 */
export async function bookAppointment({ pid, did, timeslot }) {
  const booking = { pid: String(pid), did: String(did), timeslot };
  let failure;
  try {
    await request('/appointments', { method: 'POST', body: { ...booking, amount: CONSULTATION_FEE } });
  } catch (error) {
    if (error.isRejected) throw error;
    failure = error; // The booking may still have gone through, so look for it.
  }

  const appointment = await findBooking(booking).catch(() => null);
  if (!appointment && failure) throw failure;
  if (appointment) storage.rememberAppointment(pid, appointment.aid);
  return appointment;
}

/**
 * The booking response does not include the appointment number, and there is no
 * search endpoint. Numbers are sequential, so read forward until they run out.
 */
async function findBooking({ pid, did, timeslot }) {
  const BATCH = 20;
  const last = storage.getLastAppointmentId();
  let from = last && (await getAppointment(last)) ? last : 1;
  for (;;) {
    const batch = await Promise.all(
      Array.from({ length: BATCH }, (_, i) => getAppointment(from + i)),
    );
    const match = batch.find((a) => a?.pid === pid && a.did === did && a.timeslot === timeslot);
    if (match) return match;
    if (!batch.some(Boolean)) return null;
    from += BATCH;
  }
}
