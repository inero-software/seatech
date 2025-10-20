import { Injectable } from '@angular/core';
import { EntryDTO, NoaDTO } from '../components/noa/models/form-models';
import { TreeNode } from 'primeng/api';
import { NoaState } from '../models/noa.model';
import { Quay } from '../models/quay.model';

export type NoaTableData = {
  isEntry: boolean;
  state?: NoaState;
  updateDate?: Date;
  berthNumber: string;
  eta: Date;
  etd: Date;
  vesselName?: string;
  quay?: string;
  issuer?: string | null;
  noaBid: string;
  entryNumber?: number;
  inPort: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class ArrivalsTreeService {
  noasToTreeNodes(noas: NoaDTO[], quays: Quay[]): TreeNode<NoaTableData>[] {
    const quayMap: {[key: string]: Quay} = {};
    quays.forEach(quay => {
      quayMap[quay.bid] = quay;
    });

    return noas.map(noa => this.noaToTreeNode(noa, quayMap));
  }

  noaToTreeNode(noa: NoaDTO, quayMap: {[key: string]: Quay}): TreeNode<NoaTableData> {
    const children = noa.entries.map((entry, index) => this.entryToTreeNode(entry, quayMap, index + 1)) || [];

    const earliestEta = noa.entries.reduce((earliest, entry) => entry.eta < earliest ? entry.eta : earliest, noa.entries[0].eta);
    const latestEtd = noa.entries.reduce((latest, entry) => entry.etd > latest ? entry.etd : latest, noa.entries[0].etd);

    const entryQuayBids = new Set(noa.entries.map(entry => entry.quayBid).filter(q => q));
    const entryQuayNames = Array.from(entryQuayBids).map(qbid => quayMap[qbid!]?.name).filter(name => name);
    const sortedQuayNames = entryQuayNames.sort((a, b) => a.localeCompare(b));
    const quaysString = sortedQuayNames.length > 0 ? sortedQuayNames.join(', ') : undefined;

    const anyChildInPort = children.some(child => child.data?.inPort);

    const data: NoaTableData = {
      isEntry: false,
      state: this.getNoaState(noa),
      updateDate: noa.updatedAt,
      berthNumber: noa.berthNumber!,
      eta: earliestEta,
      etd: latestEtd,
      vesselName: noa.ship.name,
      quay: noa.entries.length === 1 ? quaysString : undefined,
      issuer: noa.entries.length === 1 ? noa.entries[0].issuerFullName : undefined,
      noaBid: noa.bid!,
      inPort: anyChildInPort,
    };

    return {
      data,
      children,
    };
  }

  getNoaState(noa: NoaDTO): NoaState {
    if (!noa.entries || noa.entries.length === 0) {
      return NoaState.SUBMITTED;
    }

    if (noa.entries.length === 1) {
      return noa.entries[0].state;
    }

    const allPrivate = noa.entries.every(e => e.state === NoaState.PRIVATE);
    if (allPrivate) return NoaState.PRIVATE;

    const allAutoDraft = noa.entries.every(e => e.state === NoaState.AUTO_DRAFT);
    if (allAutoDraft) return NoaState.AUTO_DRAFT;

    const allCompleted = noa.entries.every(e => e.state === NoaState.COMPLETED);
    if (allCompleted) return NoaState.COMPLETED;

    const allVerified = noa.entries.every(e => e.state === NoaState.VERIFIED || e.state === NoaState.COMPLETED);
    if (allVerified) return NoaState.VERIFIED;

    const allDepartedOrVerified = noa.entries.every(
        e => e.state === NoaState.NOTICED_ABT_DEPARTURE || e.state === NoaState.VERIFIED || e.state === NoaState.COMPLETED
    );
    if (allDepartedOrVerified) return NoaState.NOTICED_ABT_DEPARTURE;

    return NoaState.SUBMITTED;
  }

  entryToTreeNode(entry: EntryDTO, quayMap: {[key: string]: Quay}, entryNumber: number): TreeNode<NoaTableData> {
    let arrival = entry.aisArrival;
    let departure = entry.aisDeparture;
    let now = new Date();

    let inPort = !!arrival && new Date(arrival).getTime() < now.getTime() && (!departure || new Date(departure).getTime() > now.getTime());

    const data: NoaTableData = {
      isEntry: true,
      state: entry.state,
      berthNumber: entry.berthNumber!,
      eta: entry.eta,
      etd: entry.etd,
      quay: entry.quayBid ? quayMap[entry.quayBid]?.name : undefined,
      noaBid: entry.noaBid!,
      issuer: entry.issuerFullName || undefined,
      entryNumber: entryNumber,
      inPort: inPort,
    };

    return {
      data,
    };
  }
}
