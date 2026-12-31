# Healthcare frontend

React (JavaScript) app for booking doctor appointments. It talks to the backend only through the API gateway.

## Run it

Everything together, from `healthcare-management-system`:

    docker compose up -d --build --wait

Open http://localhost:3000. The database starts empty, so add a doctor under **Clinic desk**, then register as a patient and book.

### While changing the frontend

With the backend running, use the dev server from this folder to see edits immediately:

    npm install
    npm run dev

Open http://localhost:5173.

Settings (gateway address, consultation fee) are listed in `.env.example`. They apply to the dev server. For Docker, set `VITE_CONSULTATION_FEE` in the shell or in a `.env` file next to `docker-compose.yml`, then rebuild.

## Backend limits this app works around

| Missing in the backend | What the app does |
|---|---|
| List of doctors | Remembers doctor IDs in the browser; others can be found by ID |
| A patient's appointments, and the number of a new booking | Reads forward through appointment numbers after booking, and remembers them in the browser |
| Reading bills | Shows the fee stored on the appointment |
| Doctor's fee | Uses one fee for all bookings |
| Slot dates | Books by time only |
| Login | Patients enter their ID; this is not secure |

The Docker image (`nginx.conf`) and the dev server (`vite.config.js`) both forward `/api` to the gateway. Any other hosting needs the same forwarding, because the gateway does not send CORS headers.
