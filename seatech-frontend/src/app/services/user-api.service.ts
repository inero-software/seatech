import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { UserDTO } from '../models/user.model';

@Injectable({
  providedIn: 'root'
})
export class UserApiService {
  private httpClient = inject(HttpClient);

  listUsers() {
    return this.httpClient.get('/api/users');
  }

  listPotentialIssuers() {
    return this.httpClient.get('/api/users/issuers');
  }

  enableUser(bid: string, enabled: boolean) {
    return this.httpClient.put(`/api/users/${bid}/enable`, enabled);
  }

  createUser(user: UserDTO) {
    return this.httpClient.post('/api/users', user);
  }

  updateUser(bid: String, user: UserDTO) {
    return this.httpClient.put(`/api/users/${bid}`, user);
  }

  deleteUser(bid: string) {
    return this.httpClient.delete(`/api/users/${bid}`);
  }
}
