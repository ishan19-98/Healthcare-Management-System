export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.status = status;
  }

  /** The service answered, but has no such record or rejected the input. */
  get isRejected() {
    return this.status >= 400 && this.status < 500;
  }
}

export async function request(path, { method = 'GET', body } = {}) {
  let response;
  let text;
  try {
    response = await fetch(`/api${path}`, {
      method,
      headers: body ? { 'Content-Type': 'application/json' } : undefined,
      body: body ? JSON.stringify(body) : undefined,
      signal: AbortSignal.timeout(20000),
    });
    text = await response.text();
  } catch {
    throw new ApiError('The clinic did not respond. Check your connection and try again.', 0);
  }

  // Some endpoints return JSON and others return a plain sentence.
  let data = text;
  try {
    data = JSON.parse(text);
  } catch {
    /* plain text */
  }

  if (!response.ok) {
    const fallback =
      response.status === 502 || response.status === 504
        ? 'The clinic services are not running. Start the backend and try again.'
        : 'Something went wrong at the clinic. Try again in a moment.';
    throw new ApiError(data?.message || fallback, response.status);
  }
  return data;
}
