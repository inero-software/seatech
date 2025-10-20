import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { TableModule } from 'primeng/table';
import { TranslocoDirective } from '@jsverse/transloco';
import { BlacklistApiService } from '../../services/blacklist-api.service';
import { ToastModule } from 'primeng/toast';
import { LayoutWithHeaderComponent } from '../layout-with-header/layout-with-header.component';
import { IconFieldModule } from 'primeng/iconfield';
import { InputIconModule } from 'primeng/inputicon';
import {IgnorelistApiService} from '../../services/ignorelist-api.service';
import {ImoListComponent} from "./imo-list/imo-list.component";
import { MultipleEntryListService } from "../../services/multiple-entry-list-service";

@Component({
  selector: 'app-blacklist',
  standalone: true,
  imports: [TableModule, InputTextModule, ButtonModule, FormsModule, TranslocoDirective, ToastModule, LayoutWithHeaderComponent, IconFieldModule, InputIconModule, ImoListComponent, ImoListComponent],
  templateUrl: './imo-management.component.html',
  styleUrl: './imo-management.component.scss'
})
export class ImoManagementComponent {
  blacklistService = inject(BlacklistApiService);
  ignorelistService = inject(IgnorelistApiService);
  multipleEntryListService = inject(MultipleEntryListService);
}
