import { Routes } from '@angular/router';
import { LoginComponent } from './components/login/login.component';
import { AuthGuard } from './guards/auth.guard';
import { NoaComponent } from './components/noa/noa.component';
import { ArrivalsComponent } from './components/arrivals/arrivals.component';
import { PricingComponent } from './components/pricing/pricing.component';
import { AdminPanelComponent } from './components/admin-panel/admin-panel.component';
import { PendingChangesGuard } from './guards/pending-changes.guard';
import { CalendarComponent } from './components/calendar/calendar.component';
import { ImoManagementComponent } from './components/imo-management/imo-management.component';
import { PublicCalendarGuard } from './guards/public-calendar.guard';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full',
  },
  { path: 'login', component: LoginComponent },
  {
    path: 'noa',
    component: NoaComponent,
    canActivate: [AuthGuard],
    canDeactivate: [PendingChangesGuard],
    // no data["roles"]: roles are enforced in the component, because permissions are different in new/edit mode
    // data["refreshComponent"]: when clicking "new noa" in nav, reset the form
    data: { refreshComponent: true },
  },
  { path: 'arrivals', component: ArrivalsComponent, canActivate: [AuthGuard] },
  {
    path: 'calendar',
    component: CalendarComponent,
    canActivate: [AuthGuard],
    data: { roles: ['PORT_COORDINATOR', 'PORT_CONTROLLER', 'VIEW_ONLY'], showAllQuays: false },
  },
  {
    path: 'pricing',
    component: PricingComponent,
    canActivate: [AuthGuard],
    canDeactivate: [PendingChangesGuard],
    data: { roles: ['PORT_COORDINATOR', 'PORT_CONTROLLER'] },
  },
  {
    path: 'imomanagement',
    component: ImoManagementComponent,
    canActivate: [AuthGuard],
    data: { roles: ['PORT_COORDINATOR', 'PORT_CONTROLLER'] },
  },
  {
    path: 'admin',
    component: AdminPanelComponent,
    canActivate: [AuthGuard],
    data: { roles: ['ADMIN'] },
  },
  {
    path: 'public-calendar',
    component: CalendarComponent,
    canActivate: [PublicCalendarGuard],
    data: { readonly: true, public: true, showAllQuays: true }
  }
];
