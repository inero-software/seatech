import { NoaDTO } from "../components/noa/models/form-models";

export enum NoaSortBy {
  IMO = 'IMO', UPDATE_DATE = 'UPDATE_DATE', ETA = 'ETA', ETD = 'ETD', VESSEL_NAME = 'VESSEL_NAME', QUAY = 'QUAY', ISSUER = 'ISSUER'
}

export enum SortDirection {
  ASC = 'ASC', DESC = 'DESC'
}

export enum NoaState {
  PRIVATE = 'PRIVATE',
  AUTO_DRAFT = 'AUTO_DRAFT',
  SUBMITTED = 'SUBMITTED',
  CANCELLED = 'CANCELLED',
  CONFIRMED = 'CONFIRMED',
  REJECTED = "REJECTED",
  NOTICED_ABT_DEPARTURE = "NOTICED_ABT_DEPARTURE",
  VERIFIED = "VERIFIED",
  COMPLETED = "COMPLETED",
}

export enum CargoOperations {
  SHORE_CRANE = "SHORE_CRANE",
  SELF_LOADING_OR_DISCHARGING = "SELF_LOADING_OR_DISCHARGING",
  CONVEYOR_BELT = "CONVEYOR_BELT",
  NONE = "NONE",
}

export function getNoaStateColor(status: NoaState): string {
  switch (status) {
    case NoaState.PRIVATE:
      return 'blue';
    case NoaState.AUTO_DRAFT:
      return 'turquoise';
    case NoaState.SUBMITTED:
      return 'orange';
    case NoaState.CONFIRMED:
      return 'green';
    case NoaState.REJECTED:
      return 'red';
    case NoaState.NOTICED_ABT_DEPARTURE:
      return 'purple';
    case NoaState.VERIFIED:
      return 'black';
    case NoaState.COMPLETED:
      return 'gray';
    case NoaState.CANCELLED:
      return 'gray';
    default:
      return 'black';
  }
}

export interface NoaCriteriaDto {
  dateFrom: Date;
  dateTo: Date;
  searchString: string;
  sortBy: NoaSortBy;
  sortDirection: SortDirection;
  states: NoaState[];
  searchInCompany: boolean;
  page: number;
  pageSize: number;
}

export const DEFAULT_NOA_CRITERIA: NoaCriteriaDto = {
  dateFrom: new Date(
    new Date(new Date().setDate(new Date().getDate() - 7)).setHours(0, 0)
  ),
  dateTo: new Date(new Date().setHours(23, 59)),
  searchString: '',
  sortBy: NoaSortBy.UPDATE_DATE,
  sortDirection: SortDirection.DESC,
  states: [],
  searchInCompany: true,
  page: 0,
  pageSize: 10,
};

export const noaRequestPrettyStrings: { [key: string]: string } = {
  imo: "noaDetails.imo",
  bid: "Bid",
  name: "noaDetails.vesselName",
  nationalityCode: "noaDetails.nCode",
  owner: "noaDetails.ownerName",
  maxDraftArrival: "noaDetails.draftArrival",
  maxDraftDeparture: "noaDetails.draftDeparture",
  grossTonnage: "noaDetails.gross",
  netTonnage: "noaDetails.net",
  deadweight: "noaDetails.deadweight",
  nextPort: "noaDetails.newxtPort",
  purposeOfCall: "noaDetails.callPurpose",
  length: "noa.shipData.length",
  entries: "noa.entriesSidebar.entries",
  eta: "noaDetails.eta",
  etd: "noaDetails.etd",
  aisArrival: "noaDetails.aisArrival",
  aisDeparture: "noaDetails.aisDeparture",
  dateOfArrival: "noaDetails.eta",
  callSign: "noaDetails.callSign",
  lastPort: "noaDetails.lastPort",
  typeOfCargo: "noaDetails.cargoType",
  cargoAmount: "noa.shipDetails.amountOfCargo",
  dateOfDeparture: "noaDetails.etd",
  shipType: "noaDetails.shipType",
  shipTypeOther: "noaDetails.shipTypeOther",
  cargoOperations: "noaDetails.cargoOperations",
  cargoOperationsNotes: "noa.differenceList.cargoOperationsNotes",
  remarks: "noa.differenceList.remarks",
  state: "noa.differenceList.state",
  commodityInvoiceRecipient: "noa.differenceList.commodityInvoiceRecipient",
  berthNumber: "noa.differenceList.berthNumber",
  issuer: "noa.differenceList.issuer",
  unit: "noa.differenceList.unit",
  provisions: "noa.differenceList.provisions",
  bollardFrom: "noa.differenceList.bollardFrom",
  bollardTo: "noa.differenceList.bollardTo",
  purpose: "noa.shipDetails.purposeOfCall",
  multipleEntry: "noa.multipleEntry",
};

export type NoaWithChanges = {
  noa: NoaDTO,
  previousVersion: NoaDTO,
}
