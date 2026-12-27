import { formatDate } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';

@Service()
export class Events {
  private readonly http = inject(HttpClient);

  create(date: Date): Observable<void> {
    return this.http.post<void>('/api/events', { date: formatDate(date, 'yyyy-MM-dd', 'en-US') });
  }
}
