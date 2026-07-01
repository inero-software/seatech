import { EntryDTO } from '../components/noa/models/form-models';

/**
 * Gets the arrival date for a NOA entry.
 * Returns aisArrival if available, otherwise eta.
 */
export function getArrival(entry: EntryDTO | null | undefined): Date | undefined {
  if (entry === null || entry === undefined)
    return undefined;
  return new Date(entry.aisArrival ?? entry.eta ?? undefined);
}

/**
 * Gets the departure date for a NOA entry.
 * Returns aisDeparture if available, otherwise etd.
 */
export function getDeparture(entry: EntryDTO | null | undefined): Date | undefined {
  if (entry === null || entry === undefined)
    return undefined;
  return new Date(entry.aisDeparture ?? entry.etd ?? undefined);
}
