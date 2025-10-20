import { Component, input, output } from '@angular/core';
import { TranslocoDirective } from "@jsverse/transloco";
import { CostTypeIntervalDTO } from '../../../models/cost-type.model';
import { TableModule } from 'primeng/table';
import { InputNumberModule } from 'primeng/inputnumber';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';

@Component({
  selector: 'app-intervals-table',
  standalone: true,
  imports: [TranslocoDirective, TableModule, InputNumberModule, FormsModule, ButtonModule],
  templateUrl: './intervals-table.component.html',
  styleUrl: './intervals-table.component.scss'
})
export class IntervalsTableComponent {
    intervals = input.required<CostTypeIntervalDTO[]>();
    intervalsChange = output<CostTypeIntervalDTO[]>();
    intervalsValid = output<boolean>();

    getFlippedIntervalsIndices(): Set<CostTypeIntervalDTO> {
      const intervals = this.intervals();
      const flippedIndices = new Set<CostTypeIntervalDTO>();
  
      for (let i = 0; i < intervals.length; i++) {
        const current = intervals[i];
        const currentFrom = current.from === null ? 0 : current.from;
        const currentTo = current.to === null ? Infinity : current.to;
  
        if (currentFrom >= currentTo) {
          flippedIndices.add(current);
        }
      }
  
      return flippedIndices;
    }
  
    getOverlappingIntervalsIndices(): Set<CostTypeIntervalDTO> {
      const intervals = this.intervals();
      const overlappingIndices = new Set<CostTypeIntervalDTO>();
  
      for (let i = 0; i < intervals.length; i++) {
        const current = intervals[i];
        const currentFrom = current.from === null ? 0 : current.from;
        const currentTo = current.to === null ? Infinity : current.to;
  
        for (let j = i + 1; j < intervals.length; j++) {
          const next = intervals[j];
          const nextFrom = next.from === null ? 0 : next.from;
          const nextTo = next.to === null ? Infinity : next.to;
  
          if ((currentFrom < nextTo && currentTo > nextFrom) || (nextFrom < currentTo && nextTo > currentFrom)) {
            overlappingIndices.add(current);
            overlappingIndices.add(next);
          }
        }
      }
  
      return overlappingIndices;
    }
    
    getInvalidIntervalsIndicesAndErrorMessageKey(): { intervals: Set<CostTypeIntervalDTO>, message: string | null } {
      const flippedIndices = this.getFlippedIntervalsIndices();
      if (flippedIndices.size > 0) {
        this.intervalsValid.emit(false);
        return {
          intervals: flippedIndices,
          message: 'intervalsFlippedError',
        };
      }
      
      const overlappingIndices = this.getOverlappingIntervalsIndices();
      if (overlappingIndices.size > 0) {
        this.intervalsValid.emit(false);
        return {
          intervals: overlappingIndices,
          message: 'intervalsOverlapError',
        };
      }
  
      this.intervalsValid.emit(true);
      return { intervals: new Set<CostTypeIntervalDTO>(), message: null };
    }

    addInterval() {
      let lastInterval = this.intervals().length > 0 ? this.intervals()[this.intervals().length - 1] : null;
      let lastTo = lastInterval ? lastInterval.to : null;
  
      this.intervalsChange.emit([
        ...this.intervals(),
        { from: lastTo, to: null, price: 0 }
      ]);
    }
  
    removeInterval(interval: CostTypeIntervalDTO) {
      this.intervalsChange.emit(this.intervals().filter(i => i !== interval));
    }
}
