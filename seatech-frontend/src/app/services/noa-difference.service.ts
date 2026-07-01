import { Injectable} from '@angular/core';
import { DatePipe } from '@angular/common';
import {ProvisionDTO, ProvisionQuantity} from '../models/provision.model';
import { translate } from '@jsverse/transloco';
import {CostTypeDTO, CostTypeTag} from '../models/cost-type.model';
import { EntryDTO, NoaDTO } from '../components/noa/models/form-models';

@Injectable({
  providedIn: 'root',
})
export class NoaDifferenceService {
  datePipe = new DatePipe('en-US');
  costTypes: CostTypeDTO[] = []
  ispsFee: CostTypeDTO | undefined;
  PROPOSED_DOCKING_POSITION = 'proposedDockingPosition';


  getFormattedDifferences(
      originalNoa: NoaDTO,
      editedNoa: NoaDTO,
      costTypes: CostTypeDTO[]
  ): { [berthNumber: string]: { [key: string]: { original: any; edited: any; headerOnly?: boolean } } } {
    this.costTypes = costTypes;
    this.ispsFee = costTypes.find((costType) => costType.tag === CostTypeTag.ISPS_FEE);

    const originalMap = new Map<string | null, EntryDTO>();
    const editedMap = new Map<string | null, EntryDTO>();

    (originalNoa.entries ?? []).forEach(entry => originalMap.set(entry.berthNumber ?? '', entry));
    (editedNoa.entries ?? []).forEach(entry => editedMap.set(entry.berthNumber ?? '', entry));

    const allBerthNumbers = new Set([...originalMap.keys(), ...editedMap.keys()]);
    const allDifferences: { [berthNumber: string]: { [key: string]: { original: any; edited: any } } } = {};

    // Compare top-level NoaDTO fields (excluding entries and files)
    const noaDifferences: { [key: string]: { original: any; edited: any } } = {};
    this.compareObjects(
        { ...originalNoa, entries: undefined, firstEntry: undefined, files: undefined },
        { ...editedNoa, entries: undefined, firstEntry: undefined, files: undefined },
        noaDifferences
    );
    const formattedNoaDifferences: { [key: string]: { original: any; edited: any; headerOnly?: boolean } } = {};
    this.formatDifferences(noaDifferences, formattedNoaDifferences);

    // Compare files
    let originalFileMap: { [key: string]: string } = {};
    let editedFileMap: { [key: string]: string } = {};
    (originalNoa.files ?? []).forEach(file => originalFileMap[file.originalFilename] = file.description);
    (editedNoa.files ?? []).forEach(file => editedFileMap[file.originalFilename] = file.description);

    let fileDifferences = this.compareFiles(originalFileMap, editedFileMap);
    if (fileDifferences.original.length > 0 || fileDifferences.edited.length > 0) {
      formattedNoaDifferences['files'] = fileDifferences;
    }

    if (Object.keys(formattedNoaDifferences).length > 0) {
      allDifferences['_noa'] = formattedNoaDifferences;
    }

    for (const berthNumber of allBerthNumbers) {
      const originalEntry = originalMap.get(berthNumber) ?? null;
      const editedEntry = editedMap.get(berthNumber) ?? null;
      const differences: { [key: string]: { original: any; edited: any } } = {};

      if (originalEntry && editedEntry) {
        if (editedEntry.eta) editedEntry.eta = new Date(editedEntry.eta);
        if (editedEntry.etd) editedEntry.etd = new Date(editedEntry.etd);
        if (originalEntry.eta) originalEntry.eta = new Date(originalEntry.eta);
        if (originalEntry.etd) originalEntry.etd = new Date(originalEntry.etd);
        this.compareObjects(originalEntry, editedEntry, differences);
      }

      const formattedDifferences: { [key: string]: { original: any; edited: any; headerOnly?: boolean } } = {};
      this.formatDifferences(differences, formattedDifferences);

      if (Object.keys(formattedDifferences).length > 0) {
        allDifferences[berthNumber ?? ''] = formattedDifferences;
      }
    }
    return allDifferences;
  }

  private compareObjects(
    prevObj: any,
    currentObj: any,
    differences: { [key: string]: { original: any; edited: any } }
  ) {
    const excludedKeys = [
      'quayBid',
      'updatedAt',
      'state',
      'rejectionComment',
      'issuerFullName',
      'cargoAmount',
      'typeOfCargo',
      'invoiceDues',
      'issuer',
      'companyId',
      'berthNumber',
      'noaBid',
      'bid',
      'aggregateInvoiceDues',
      'issuerPortStaffMember',
      "effectiveArrival",
      "effectiveDeparture",
    ];
    const dateKeys = [
      'eta', 
      'etd', 
      'aisArrival', 
      'aisDeparture'
    ];
    const provisionArrayKey = 'provisions';
    const proposedDockingPositionFields = ['x', 'y', 'width', 'height', 'rotation'];

    if (!prevObj || !currentObj) return;

    for (const key in currentObj) {
      if (excludedKeys.includes(key) || !currentObj.hasOwnProperty(key)) continue;

      if (proposedDockingPositionFields.includes(key)) {
        if (prevObj[key] !== currentObj[key] && !differences[this.PROPOSED_DOCKING_POSITION]) {
          differences[this.PROPOSED_DOCKING_POSITION] = { original: null, edited: null };
        }
        continue;
      }

      const originalValue = prevObj[key];
      const editedValue = currentObj[key];

      if ((originalValue instanceof Date && editedValue instanceof Date) || dateKeys.includes(key)) {
        // dates
        let origDate = new Date(originalValue);
        let editDate = new Date(editedValue);
        if (
          new Date(origDate.setSeconds(0, 0)).toISOString() !==
          new Date(editDate.setSeconds(0, 0)).toISOString()
        ) {
          differences[key] = {
            original: originalValue ? this.datePipe.transform(origDate, 'dd/MM/yyyy HH:mm') : null,
            edited: editedValue ? this.datePipe.transform(editDate, 'dd/MM/yyyy HH:mm') : null,
          };
        }
      }
      else if (Array.isArray(originalValue) && Array.isArray(editedValue)) {
        // arrays
        if (key === provisionArrayKey) {
          this.compareProvisionArrays(originalValue as ProvisionDTO[], editedValue as ProvisionDTO[], differences);
        }
        else {
          for (let i = 0; i < Math.min(originalValue.length, editedValue.length); i++) {
            this.compareObjects(originalValue[i], editedValue[i], differences);
          }
          if (originalValue.length !== editedValue.length) {
            differences[key] = {
              original: originalValue.length,
              edited: editedValue.length,
            };
          }
        }
      }
      else if (key === this.PROPOSED_DOCKING_POSITION && typeof originalValue === 'object' && typeof editedValue === 'object') {
        this.compareObjects(originalValue, editedValue, differences);
      }
      else if (typeof originalValue === 'object' && typeof editedValue === 'object') {
        // objects (ship, details)
        this.compareObjects(originalValue, editedValue, differences);
      }
      else if (!(originalValue === undefined && editedValue === null) && originalValue !== editedValue) {
        // values
        differences[key] = { original: originalValue, edited: editedValue };
      }
    }
  }

  compareFiles(originalFileMap: { [key: string]: string; }, editedFileMap: { [key: string]: string; }): { edited: string[], original: string[] } {
    let original: string[] = [];
    let edited: string[] = [];
    
    const allFilenames = new Set([...Object.keys(originalFileMap), ...Object.keys(editedFileMap)]);
    allFilenames.forEach(filename => {
      let existed = originalFileMap.hasOwnProperty(filename);
      let exists = editedFileMap.hasOwnProperty(filename);

      const originalDescription = originalFileMap[filename] || '';
      const editedDescription = editedFileMap[filename] || '';

      if (existed !== exists || originalDescription !== editedDescription) {
        let originalText = originalDescription ? `${filename} (${originalDescription})` : `${filename}`;
        let editedText = editedDescription ? `${filename} (${editedDescription})` : `${filename}`;

        original.push(existed ? originalText : '');
        edited.push(exists ? editedText : 'removed');
      }
    });

    return { original, edited };
  }

  private compareProvisionArrays(
    originalProvisions: ProvisionDTO[],
    editedProvisions: ProvisionDTO[],
    differences: { [key: string]: any }
  ) {
    const key = 'provisions';
    differences[key] = differences[key] || [];
    const origCopy = [...originalProvisions], editCopy = [...editedProvisions];

    // Remove exact matches
    for (let i = origCopy.length - 1; i >= 0; i--) {
      const origSer = this.serializeProvision(origCopy[i]);
      const matchIdx = editCopy.findIndex(ep => this.serializeProvision(ep) === origSer);
      if (matchIdx !== -1) {
        origCopy.splice(i, 1);
        editCopy.splice(matchIdx, 1);
      }
    }

    const byBid = (arr: ProvisionDTO[]) =>
      arr.reduce((map, p) => {
        if (!map.has(p.costTypeBid)) map.set(p.costTypeBid, []);
        map.get(p.costTypeBid)!.push(p);
        return map;
      }, new Map<string, ProvisionDTO[]>());

    const editedByBid = byBid(editCopy), originalByBid = byBid(origCopy);

    // Removed or edited
    for (const [bid, origList] of originalByBid.entries()) {
      const editList = editedByBid.get(bid) || [];
      for (const orig of origList) {
        const idx = editList.findIndex(ed => !this.areProvisionsEqual(orig, ed));
        if (idx !== -1) {
          const edited = editList.splice(idx, 1)[0];
          differences[key].push({ original: orig, edited });
        } else {
          differences[key].push({ original: orig, edited: 'removed' });
        }
      }
    }

    // Added
    for (const editList of editedByBid.values()) {
      for (const ed of editList) {
        differences[key].push({ original: '', edited: ed });
      }
    }

    if (!differences[key].length) delete differences[key];
  }

  private serializeProvision(prov: ProvisionDTO): string {
    const normalizedQuantities = prov.quantities.map(q => ({
      quantity: q.quantity ?? null,
      unit: q.unit ?? null
    })).sort((a, b) => JSON.stringify(a).localeCompare(JSON.stringify(b)));

    return JSON.stringify({
      costTypeBid: prov.costTypeBid ?? null,
      recipient: prov.recipient ?? null,
      commodityDirection: prov.commodityDirection ?? null,
      quantities: normalizedQuantities
    });
  }


  private areProvisionsEqual(a: ProvisionDTO, b: ProvisionDTO): boolean {
    return (
      a.costTypeBid === b.costTypeBid &&
      a.recipient === b.recipient &&
      a.commodityDirection === b.commodityDirection &&
      this.areQuantitiesEqual(a.quantities, b.quantities)
    );
  }

  private areQuantitiesEqual(q1: ProvisionQuantity[], q2: ProvisionQuantity[]): boolean {
    if (q1.length !== q2.length) return false;

    const sorted1 = [...q1].sort((a, b) => JSON.stringify(a).localeCompare(JSON.stringify(b)));
    const sorted2 = [...q2].sort((a, b) => JSON.stringify(a).localeCompare(JSON.stringify(b)));

    return sorted1.every((val, i) => JSON.stringify(val) === JSON.stringify(sorted2[i]));
  }

  private getProvisionName(costTypeBid: string): string {
    const costType = this.costTypes.find(costType => costType.bid === costTypeBid);
    return costType ? costType.name : "";
  }

  private formatDifferences(
    differences: { [p: string]: { original: any; edited: any } },
    formattedDifferences: any
  ) {
    for (const key in differences) {
      if (differences.hasOwnProperty(key)) {
        const original = differences[key].original;
        const edited = differences[key].edited;

        if (key === this.PROPOSED_DOCKING_POSITION) {
          formattedDifferences[key] = {
            original: null,
            edited: null,
            headerOnly: true
          };
          continue;
        }

        if (Array.isArray(differences[key])) {
          formattedDifferences[key] = {
            original: differences[key].map((item: any) =>
              this.formatSingleValue(item.original)
            ),
            edited: differences[key].map((item: any) =>
              this.formatSingleValue(item.edited)
            ),
          };
        } else {
          formattedDifferences[key] = {
            original: this.formatSingleValue(original),
            edited: this.formatSingleValue(edited),
          };
        }
      }
    }
  }

  private formatSingleValue(value: any): string | string[] {
    if (value instanceof Date) {
      return <string>this.datePipe.transform(value, 'EEE dd/MM/yyyy HH:mm:ss');
    } else if (Array.isArray(value)) {
      if (value.length === 0) {
        return translate('noa.none');
      } else {
        return value
          .filter((provision) => provision.quantities != null)
          .map((provision: ProvisionDTO) => {
            let costType = this.getProvisionName(provision.costTypeBid);
            const quantities = provision.quantities
              .map((q) => `${q.quantity} ${q.unit ?? ''}`)
              .join(', ');
            const direction = provision.commodityDirection
              ? ` | ${translate('noa.shipDetails.action')}: ${provision.commodityDirection}`
              : '';
            const recipient = provision.recipient
              ? ` | ${translate('noa.shipDetails.invoiceRecipient')}: ${provision.recipient}`
              : '';
            return `${costType}, ${quantities}${direction}${recipient}`;
          });
      }
    }

    if (value && value.costTypeBid && value.quantities) {
      let costType = this.getProvisionName(value.costTypeBid);
      const quantities = value.quantities
        .map(
          (q: { quantity: any; unit: null | undefined }) =>
            `${q.quantity} ${q.unit ?? ''}`
        )
        .join(', ');
      const direction = value.commodityDirection
        ? ` | ${translate('noa.shipDetails.action')}: ${value.commodityDirection}`
        : '';
      const recipient = value.recipient
        ? ` | ${translate('noa.shipDetails.invoiceRecipient')}: ${value.recipient}`
        : '';
      return `${costType}, ${quantities}${direction}${recipient}`;
    }
    return value;
  }

  hasProposedDockingPositionChanged(
    noa: NoaDTO | undefined,
    formattedDifferences: { [bid: string]: { [key: string]: { original: any; edited: any; headerOnly?: boolean } } },
    selectedEntry: any
  ): boolean {
    if (!noa || !noa.entries || noa.entries.length === 0) {
      return false;
    }

    if (formattedDifferences && selectedEntry) {
      const berthNumber = selectedEntry.berthNumber;
      if (berthNumber) {
        const entryDifferences = formattedDifferences[berthNumber];
        return entryDifferences && entryDifferences.hasOwnProperty(this.PROPOSED_DOCKING_POSITION);
      }
    }

    return false;
  }
}
