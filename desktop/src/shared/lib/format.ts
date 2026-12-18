const number = new Intl.NumberFormat('en-US', { maximumFractionDigits: 2 });
const day = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', timeZone: 'UTC' });
const date = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC' });
const wibDay = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', timeZone: 'Asia/Jakarta' });
const wib = new Intl.DateTimeFormat('en-GB', {
  day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit', timeZone: 'Asia/Jakarta',
});
const signedNumber = new Intl.NumberFormat('en-US', { signDisplay: 'exceptZero', maximumFractionDigits: 1 });

export const formatCount = (value: number) => number.format(value);
export const formatSigned = (value: number) => signedNumber.format(value);
export const shortDay = (value: string) => day.format(new Date(value));
export const fullDay = (value: string) => date.format(new Date(value));
export const shortTimestamp = (value: string) => wibDay.format(new Date(value));
export const timestamp = (value: string) => `${wib.format(new Date(value))} WIB`;

export function shiftCalendarDay(value: string, amount: number): string {
  const next = new Date(`${value}T00:00:00Z`);
  next.setUTCDate(next.getUTCDate() + amount);
  return next.toISOString().slice(0, 10);
}

export function calendarDate(value: string) {
  return new Date(`${value}T12:00:00Z`);
}

export function toCalendarValue(value: Date) {
  const month = String(value.getMonth() + 1).padStart(2, '0');
  const day = String(value.getDate()).padStart(2, '0');
  return `${value.getFullYear()}-${month}-${day}`;
}

export function labelSlug(value: string) {
  const text = value.replaceAll('-', ' ');
  return text.charAt(0).toUpperCase() + text.slice(1);
}

export function pngBytes(dataUrl: string) {
  const prefix = 'data:image/png;base64,';
  if (!dataUrl.startsWith(prefix)) throw new Error('The chart did not produce a PNG.');
  return Uint8Array.from(atob(dataUrl.slice(prefix.length)), (character) => character.charCodeAt(0));
}
