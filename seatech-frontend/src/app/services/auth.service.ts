import {inject, Injectable} from '@angular/core';
import {KeycloakService} from 'keycloak-angular';
import { EntryDTO } from '../components/noa/models/form-models';
import { NoaState } from '../models/noa.model';
import { KeycloakProfile } from 'keycloak-js';

const PORT_CONTROLLER = 'PORT_CONTROLLER';
const PORT_COORDINATOR = 'PORT_COORDINATOR';
const SHIPPING_AGENT = 'SHIPPING_AGENT';
const SHIP_ADMIN = 'SHIP_ADMIN';
const NOA_CREATORS = [SHIPPING_AGENT, SHIP_ADMIN, PORT_COORDINATOR, PORT_CONTROLLER];
const PORT_STAFF = [PORT_CONTROLLER, PORT_COORDINATOR];
const SHIPPING_ROLES = [SHIP_ADMIN, SHIPPING_AGENT];
const EDITABLE_STATES = [NoaState.PRIVATE, NoaState.SUBMITTED, NoaState.CONFIRMED, NoaState.REJECTED];

const ROLES_BY_PRIORITY = ['ADMIN', PORT_CONTROLLER, PORT_COORDINATOR, SHIP_ADMIN, SHIPPING_AGENT, 'VIEW_ONLY'];

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  keycloakService: KeycloakService = inject(KeycloakService);

  getUserProfile(): Promise<KeycloakProfile> {
    return this.keycloakService.getKeycloakInstance()?.loadUserProfile();
  }

  getUserRolesSortedByPriority(): string[] {
    const roles = this.getUserRoles();
    return ROLES_BY_PRIORITY.filter(role => roles.includes(role));
  }

  getUserRoles(): string[] {
    return this.keycloakService.getUserRoles(false, 'seatech-resource-server');
  }

  getUserRole(): string | undefined {
    const roles = this.getUserRoles();
    return roles?.[0];
  }

  checkIfContainsRoles(roles: string[]): boolean {
    const userRoles: string[] = this.keycloakService.getUserRoles();
    return roles.some(role => userRoles.includes(role));
  }

  async signOut() {
    await this.keycloakService.logout(window.location.origin + '/login');
  }

  canEditEntry(entry: EntryDTO): boolean {
    let userData = this.keycloakService.getKeycloakInstance()
    let companyId : number | undefined = userData.tokenParsed ? userData.tokenParsed['company'] : undefined;
    let userId = userData.subject;

    // Viewers cannot edit
    if(this.checkIfContainsRoles(['VIEW_ONLY'])) {
      return false;
    }

    // In particular, Port Coordinator can edit a NoD before marking it as verified
    if(this.checkIfContainsRoles([PORT_COORDINATOR]) && entry.state == NoaState.NOTICED_ABT_DEPARTURE) {
      return true;
    }

    // Port Staff cannot edit other users private noas
    if(this.isPortStaff() && entry.state == NoaState.PRIVATE && entry.issuer !== userId) {
      return false;
    }

    // shipping agents and ship admins can only edit noas within their comapny
    if(this.isShippingRole() && !this.isPortStaff() && entry.issuer !== "" && entry.issuer !== userId) {
      return entry.companyId === companyId;
    }

    // cannot edit past noas
    if (!EDITABLE_STATES.includes(entry.state!)) {
      return false;
    }

    return true;
  }

  isWithinUserCompany(entryDTO: EntryDTO): boolean {
    let userData = this.keycloakService.getKeycloakInstance()
    let companyId : number | undefined = userData.tokenParsed ? userData.tokenParsed['company'] : undefined;
    return entryDTO.companyId === companyId;
  }

  canEditCargoAmountOnly(entryDTO: EntryDTO): boolean {
    return this.isNoaCreator() &&
      entryDTO.issuer === this.getUserId() &&
      entryDTO.state === NoaState.NOTICED_ABT_DEPARTURE;
  }

  isNoaCreator(): boolean {
    return this.checkIfContainsRoles(NOA_CREATORS);
  }

  isPortCoordinator(): boolean {
    return this.checkIfContainsRoles([PORT_COORDINATOR]);
  }

  isPortStaff(): boolean {
    return this.checkIfContainsRoles(PORT_STAFF);
  }

  isShippingRole(): boolean {
    return this.checkIfContainsRoles(SHIPPING_ROLES);
  }

  getUserId() {
    return this.keycloakService.getKeycloakInstance().subject;
  }

  getUserFirstAndLastName(): string {
    const token = this.keycloakService.getKeycloakInstance()?.tokenParsed;
    return `${token!['given_name'] ?? ''} ${token!['family_name'] ?? ''}`;
  }
}
