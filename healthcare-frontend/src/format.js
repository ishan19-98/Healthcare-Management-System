const money = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 2,
  minimumFractionDigits: 0,
});
export const formatMoney = (amount) => money.format(amount);

/** "14:30" -> "2:30 PM" */
export function formatTime(time) {
  const [hours, minutes] = time.split(':');
  const h = Number(hours);
  return `${h % 12 || 12}:${minutes} ${h < 12 ? 'AM' : 'PM'}`;
}

export const initials = (name) =>
  name
    .replace(/^dr\.?\s+/i, '')
    .split(/\s+/)
    .slice(0, 2)
    .map((word) => word[0])
    .join('')
    .toUpperCase();

export const doctorName = (name) => (/^dr\b/i.test(name) ? name : `Dr. ${name}`);
