import { inject, Component } from '@angular/core';
import { NavbarComponent } from "../navbar/navbar.component";
import { SidebarComponent } from "../sidebar/sidebar.component";
import { KeycloakService } from "keycloak-angular";
import { NgIf } from "@angular/common";

@Component({
  selector: 'app-layout-with-header',
  standalone: true,
  imports: [NavbarComponent, SidebarComponent, NgIf],
  templateUrl: './layout-with-header.component.html',
  styleUrl: './layout-with-header.component.scss'
})
export class LayoutWithHeaderComponent {
  private keycloakService = inject(KeycloakService);

  isLoggedIn() {
    return this.keycloakService.isLoggedIn();
  }
}
