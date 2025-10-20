import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { from, Observable, of, switchMap, tap } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root',
})
export class StaticResourceService {
  private readonly MAP_IMAGE_KEY = 'cachedMapImage';
  private readonly ANNOTATIONS_KEY = 'cachedAnnotations';

  private readonly STATIC_RESOURCE_API_URL = `api/map/${environment.portName}`;
  private readonly MAP_IMAGE_URL = `${this.STATIC_RESOURCE_API_URL}/map.png`;
  private readonly ANNOTATIONS_URL = `${this.STATIC_RESOURCE_API_URL}/annotations.json`;

  private dbPromise = this.initIndexedDB();

  httpClient: HttpClient = inject(HttpClient);

  private initIndexedDB(): Promise<IDBDatabase> {
    return new Promise((resolve, reject) => {
      const request = indexedDB.open('StaticResourceCache', 1);
      request.onupgradeneeded = () =>
        request.result.createObjectStore('resources');
      request.onsuccess = () => resolve(request.result);
      request.onerror = () => reject(request.error);
    });
  }

  private async getFromIndexedDB(key: string): Promise<any> {
    return this.dbPromise.then(
      (db) =>
        new Promise((resolve, reject) => {
          const request = db
            .transaction('resources', 'readonly')
            .objectStore('resources')
            .get(key);
          request.onsuccess = () => resolve(request.result);
          request.onerror = () => reject(request.error);
        }),
    );
  }

  private async saveToIndexedDB(key: string, value: any): Promise<void> {
    return this.dbPromise.then(
      (db) =>
        new Promise((resolve, reject) => {
          const request = db
            .transaction('resources', 'readwrite')
            .objectStore('resources')
            .put(value, key);
          request.onsuccess = () => resolve();
          request.onerror = () => reject(request.error);
        }),
    );
  }

  fetchResource<T>(key: string, url: string, options?: any): Observable<T> {
    return from(this.getFromIndexedDB(key)).pipe(
      switchMap((cached) =>
        cached
          ? of(cached)
          : this.httpClient
              .get<T>(url, options)
              .pipe(tap((data) => this.saveToIndexedDB(key, data))),
      ),
    );
  }

  fetchMapImage(): Observable<Blob> {
    return this.fetchResource<Blob>(this.MAP_IMAGE_KEY, this.MAP_IMAGE_URL, {
      responseType: 'blob',
    });
  }

  fetchMapAnnotations(): Observable<any> {
    return this.fetchResource<any>(this.ANNOTATIONS_KEY, this.ANNOTATIONS_URL);
  }
}
