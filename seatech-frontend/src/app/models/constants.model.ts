export type Enums = {
    costCategory: string[];
    costTypeTag: string[];
    noaSortBy: string[];
    sortDirection: string[];
    cargoOperations: string[];
    shipType: string[];
    noaState: string[];
    role: string[];
    exportColumn: string[];
};

export type DefaultEtdSettings = {
  plusDays: number,
  timeRelative: boolean,
  hour: number,
  minute: number
};

export type DocumentUploadSettings = {
    maxDocumentSizeMb: number,
    maxTotalDocumentsSizeMb: number,
    allowedDocumentExtensions: string[],
}

export type ServerFeatures = {
    defaultEtd: DefaultEtdSettings | null,
    documentUpload: DocumentUploadSettings | null,
    calculateDaysByHours: boolean,
    defaultCallPurpose: string | null,
    defaultCargoOperations: string | null,
    lastPortOptional: boolean,
    nextPortOptional: boolean,
    sendMapScreenshotInEmailAfterConfirm: boolean, // TODO: #157
    defaultExportColumns: string[],
}

export type ServerConfig = {
    portContactEmail: string;
    features: ServerFeatures;
};