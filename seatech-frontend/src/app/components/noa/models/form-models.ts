import { NoaState, CargoOperations } from '../../../models/noa.model';
import { ProvisionDTO } from '../../../models/provision.model';

// keep in sync with pl.inero.seatech.vesselfinderapi.boundary.dto.VesselDetailsDTO
export interface ShipForm {
  imo: string;
  vesselName: string;
  nationalityCode: string;
  ownerName: string;
  maxDraftArrival: number;
  maxDraftDeparture: number;
  grossTonnage: number;
  netTonnage: number;
  deadweight: number;
  eta: Date;
  etd: Date;
  aisArrival: Date | null;
  aisDeparture: Date | null;
  callSign: string;
  nextPort: string;
  length: number;
  shipType: string;
}

export interface ShipDetailsForm {
  purposeOfCall: string;
  lastPort: string;
}

export interface ServicesForm {
  cargoOperations: CargoOperations;
  cargoOperationsNotes: string;
  remarks: string;
}

// keep in sync with pl.inero.seatech.noa.boundary.controllers.dto.NoaDTO
export interface NoaDTO {
  bid?: string;
  updatedAt?: Date;
  entries: EntryDTO[];
  ship: ShipDTO;
  berthNumber?: string | null;
  multipleEntry: boolean;
  companyName: string | null;
}

export type EntryDTO = {
  noaBid: string | null;
  bid: string | null;
  eta: Date;
  etd: Date;
  state: NoaState;
  rejectionComment?: string;
  aisArrival: Date | null;
  aisDeparture: Date | null;
  maxDraftArrival: number;
  maxDraftDeparture: number;
  completed: boolean;
  berthNumber: string | null;
  nextPort: string;
  lastPort: string;
  purpose: string;
  cargoOperations: CargoOperations;
  cargoOperationsNotes: string;
  remarks: string;
  quayBid: string | null;
  bollardFrom: number | null;
  bollardTo: number | null;
  invoiceDues?: InvoiceDues;
  provisions: ProvisionDTO[];
  issuer: string | null;
  issuerFullName: string | null;
  companyId: number | null;
};

export type ShipDTO = {
  imo: string;
  name: string;
  owner: string;
  shipType: ShipType;
  shipTypeOther: string | null;
  nationalityCode: string;
  callSign: string;
  netTonnage: number;
  grossTonnage: number;
  deadweight: number;
  length: number;
};

export enum ShipType {
  COMMODITY = 'COMMODITY',
  TUGBOAT = 'TUGBOAT',
  WORKBOAT = 'WORKBOAT',
  BARGE_PONTOON = 'BARGE_PONTOON',
  FISHING = 'FISHING',
  PATROL = 'PATROL',
  OTHER = 'OTHER'
}

export const ALL_SHIP_TYPES = [
  ShipType.COMMODITY,
  ShipType.TUGBOAT,
  ShipType.WORKBOAT,
  ShipType.BARGE_PONTOON,
  ShipType.FISHING,
  ShipType.PATROL,
  ShipType.OTHER
];

export type ProvisionPriceDTO = {
  bid: string;
  price: string;
  currency: string;
}

export type RecipientDues = {
  dues: ProvisionPriceDTO[];
  totals: {[currency: string]: string};
  recipient: string;
}

export type InvoiceDues = {
  commodityDues: RecipientDues[];
  shippingDues: ProvisionPriceDTO[];
  sharedShippingDues: ProvisionPriceDTO[];
  serviceDues: RecipientDues | null;
  commodityDuesTotals: {[currency: string]: string};
  shippingDuesTotals: {[currency: string]: string};
  sharedShippingDuesTotals: {[currency: string]: string};
  duesTotals: {[currency: string]: string};
  shippingDuesBasedOnAis: boolean;
  calculatedOnFrontend?: boolean;
};

export const EMPTY_INVOICE_DUES: InvoiceDues = {
  commodityDues: [],
  shippingDues: [],
  sharedShippingDues: [],
  serviceDues: null,
  commodityDuesTotals: {},
  shippingDuesTotals: {},
  sharedShippingDuesTotals: {},
  duesTotals: {},
  shippingDuesBasedOnAis: false,
  calculatedOnFrontend: true,
};

export const SHIP_FORM_MOCK: ShipForm = {
  imo: '1234567',
  vesselName: 'Vessel',
  nationalityCode: 'PL',
  ownerName: 'Owner',
  maxDraftArrival: 10.0,
  maxDraftDeparture: 10.0,
  grossTonnage: 1000,
  netTonnage: 500,
  deadweight: 500,
  eta: new Date(),
  etd: new Date(new Date().getTime() + 24 * 60 * 60 * 1000),
  aisArrival: null,
  aisDeparture: null,
  callSign: 'ABCD',
  nextPort: 'Next Port',
  shipType: ShipType.COMMODITY,
  length: 100,
};

export const SHIP_DETAILS_FORM_MOCK: ShipDetailsForm = {
  purposeOfCall: 'Other',
  lastPort: 'Last Port',
};

export const SERVICES_FORM_MOCK: ServicesForm = {
  cargoOperationsNotes: 'Notes',
  remarks: 'Remarks',
  cargoOperations: CargoOperations.SHORE_CRANE
};
