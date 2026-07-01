import { Injectable } from '@angular/core';
import { CanActivate, Router } from '@angular/router';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class PublicCalendarGuard implements CanActivate {
  constructor(private router: Router) {}

  canActivate(): boolean {
    if (environment.enablePublicCalendar) {
      return true;
    }
    
    // Redirect to login if public calendar is not enabled
    this.router.navigate(['/login']);
    return false;
  }
}
