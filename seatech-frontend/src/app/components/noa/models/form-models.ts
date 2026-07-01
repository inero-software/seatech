import { DocumentDTO } from '../../../models/document.model';
import { NoaState } from '../../../models/noa.model';
import { ProvisionDTO } from '../../../models/provision.model';
import { ProposedDockingPositionDTO } from '../../../models/map-selection.model';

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
  callSign: string | null;
  nextPort: string;
  nextPortCode: string;
  nextPortCountryCode: string;
  length: number;
  shipType: string;
}

export interface ShipDetailsForm {
  purposeOfCall: string;
  lastPort: string;
  lastPortCode: string;
  lastPortCountryCode: string;
}

export interface ServicesForm {
  cargoOperations: string; // One of the values from the /enums endpoint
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
  aggregateInvoiceDues: AggregateInvoiceDues | undefined;
  files: DocumentDTO[] | null;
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
  nextPortCode: string;
  nextPortCountryCode: string;
  lastPortCode: string;
  lastPortCountryCode: string;
  purpose: string;
  cargoOperations: string; // One of the values from the /enums endpoint
  cargoOperationsNotes: string;
  remarks: string;
  quayBid: string | null;
  bollardFrom: number | null;
  bollardTo: number | null;
  invoiceDues?: InvoiceDues;
  provisions: ProvisionDTO[];
  issuer: string | null;
  issuerFullName: string | null;
  issuerPortStaffMember: boolean | null;
  companyId: number | null;
  proposedDockingPosition?: ProposedDockingPositionDTO | null;
};

export type ShipDTO = {
  imo: string;
  name: string;
  owner: string;
  shipType: string; // One of the values from the /enums endpoint
  shipTypeOther: string | null;
  nationalityCode: string;
  callSign: string;
  netTonnage: number;
  grossTonnage: number;
  deadweight: number;
  length: number;
};

export type ProvisionPriceDTO = {
  bid: string;
  price: string;
  currency: string;
  pricePer: string;
  quantities: QuantityDTO[] | null
}

export type QuantityDTO = {
  amount: string;
  unit: string | null;
};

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

export type AggregateInvoiceDues = {  
  // Shipping dues calculated per NoA
  sharedShippingDues: ProvisionPriceDTO[];
  sharedShippingDuesTotals: {[currency: string]: string};

  // Totals of all entries in NoA
  shippingDuesTotals: {[currency: string]: string};
  duesTotals: {[currency: string]: string};

  // recipient -> (currency -> amount)
  recipientTotals: {[recipient: string]: {[currency: string]: string}};
}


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
  nextPortCode: 'XXXXX',
  nextPortCountryCode: "XX",
  shipType: "COMMODITY",
  length: 100,
};

export const SHIP_DETAILS_FORM_MOCK: ShipDetailsForm = {
  purposeOfCall: 'Other',
  lastPort: 'Last Port',
  lastPortCode: 'XXXXX',
  lastPortCountryCode: "XX"
};

export const SERVICES_FORM_MOCK: ServicesForm = {
  cargoOperationsNotes: 'Notes',
  remarks: 'Remarks',
  cargoOperations: "SHORE_CRANE"
};
