import { Directive, effect, inject, input, TemplateRef, ViewContainerRef } from '@angular/core';
import { KeycloakService } from 'keycloak-angular';

@Directive({
  selector: '[appRolesAllowed]',
  standalone: true
})
export class RolesAllowedDirective {
  roles = input<string | string[]>([], {alias: "appRolesAllowed"});
  private keycloak = inject(KeycloakService);
  private templateRef = inject(TemplateRef);
  private viewContainerRef = inject(ViewContainerRef);

  constructor() {
    effect(() => {
      let allowed = false;

      if(typeof this.roles() === "string") {
        allowed = this.keycloak.getUserRoles().includes(this.roles() as string);
      }
      else {
        allowed = (this.roles() as string[]).some((role) => this.keycloak.getUserRoles().includes(role));
      }

      if (allowed) {
        this.viewContainerRef.createEmbeddedView(this.templateRef);
      }
      else {
        this.viewContainerRef.clear();
      }
    });
  }
}
