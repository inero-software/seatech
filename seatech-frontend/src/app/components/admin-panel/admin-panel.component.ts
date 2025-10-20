import { Component, signal } from '@angular/core';
import { ConfirmationService } from 'primeng/api';
import { LayoutWithHeaderComponent } from '../layout-with-header/layout-with-header.component';
import { ToastModule } from 'primeng/toast';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { CompaniesComponent } from "./companies/companies.component";
import { NoasComponent } from "./noas/noas.component";
import { UsersComponent } from './users/users.component';
import { CompanyDTO } from '../../models/company-model';
import { TabViewModule } from 'primeng/tabview';
import { TranslocoDirective } from '@jsverse/transloco';
import { environment } from '../../../environments/environment';

@Component({
  selector: 'app-admin-panel',
  standalone: true,
  imports: [LayoutWithHeaderComponent, ToastModule, ConfirmDialogModule, CompaniesComponent, NoasComponent, UsersComponent, TabViewModule, TranslocoDirective],
  providers: [ConfirmationService],
  templateUrl: './admin-panel.component.html',
  styleUrl: './admin-panel.component.scss'
})
export class AdminPanelComponent {
  companies = signal<CompanyDTO[]>([]);

  canShowNoasTab = !environment.production;
}
