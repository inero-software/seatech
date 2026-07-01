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

// Returns the number of different dates the time interval covers. (inclusive of start and end dates)
export function datesBetween(from: Date | null | undefined, to: Date | null | undefined): number {
  if (!from || !to) return 0;

  const fromDate = new Date(from.getFullYear(), from.getMonth(), from.getDate());
  const toDate = new Date(to.getFullYear(), to.getMonth(), to.getDate());

  const diffTime = Math.abs(toDate.getTime() - fromDate.getTime());
  return Math.round(diffTime / (1000 * 60 * 60 * 24)) + 1;
}