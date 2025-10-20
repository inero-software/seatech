export function getTimezoneOffset(date: Date | string): string {
  const offset = new Date(date).getTimezoneOffset();
  const hours = Math.abs(Math.floor(offset / 60));
  const minutes = Math.abs(offset % 60);
  const sign = offset > 0 ? '-' : '+';
  return `${sign}${padZero(hours)}:${padZero(minutes)}`;
}

export function padZero(value: number): string {
  return value < 10 ? '0' + value : value.toString();
}

export function validDate(time: any): boolean {
  if (!time) {
    return false;
  }
  const date = new Date(time);
  
  return date.getTime() > 0;
}

export function daysBetween(from: Date | null | undefined, to: Date | null | undefined): number {
  if (!from || !to) return 0;

  const diffTime = Math.abs(to.getTime() - from.getTime());
  return Math.ceil(diffTime / (1000 * 60 * 60 * 24));
}