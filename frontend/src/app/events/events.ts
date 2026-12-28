import { formatDate } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { CatalogItem } from './catalog-item';

export interface NewEvent {
  date: Date;
  suggestedTime: string | null;
  suggestedItems: CatalogItem[];
}

@Service()
export class Events {
  private readonly http = inject(HttpClient);

  create({ date, suggestedTime, suggestedItems }: NewEvent): Observable<void> {
    return this.http.post<void>('/api/events', {
      date: formatDate(date, 'yyyy-MM-dd', 'en-US'),
      suggestedTime,
      suggestedItems: suggestedItems.map(({ kind, externalId }) => ({ kind, externalId })),
    });
  }
}
