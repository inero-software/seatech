import { Component, input } from '@angular/core';
import {CommonModule, KeyValuePipe} from '@angular/common';
import {noaRequestPrettyStrings} from '../../../models/noa.model';
import { TranslocoDirective } from '@jsverse/transloco';
import { EntryDTO } from '../models/form-models';

@Component({
  selector: 'app-noa-difference-list',
  standalone: true,
  imports: [KeyValuePipe, CommonModule, TranslocoDirective],
  templateUrl: './noa-difference-list.component.html',
  styleUrl: './noa-difference-list.component.scss'
})
export class NoaDifferenceListComponent {

  formattedDifferences = input.required<{ [bid: string]: { [key: string]: { original: any; edited: any } } }>();
  noaRequestPrettyStrings = noaRequestPrettyStrings
  comment = input.required<string | undefined>();
  protected readonly Array = Array;
  selectedEntry = input<EntryDTO>();
}
