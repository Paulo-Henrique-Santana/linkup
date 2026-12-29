import { formatDate } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { inject, Service } from '@angular/core';
import { Observable } from 'rxjs';
import { CatalogItem } from './catalog-item';
import { EventDetails } from './event-details';

export interface NewEvent {
  date: Date;
  suggestedTime: string | null;
  suggestedItems: CatalogItem[];
}

export interface CreatedEvent {
  inviteCode: string;
}

@Service()
export class Events {
  private readonly http = inject(HttpClient);

  create({ date, suggestedTime, suggestedItems }: NewEvent): Observable<CreatedEvent> {
    return this.http.post<CreatedEvent>('/api/events', {
      date: formatDate(date, 'yyyy-MM-dd', 'en-US'),
      suggestedTime,
      suggestedItems: suggestedItems.map(({ kind, externalId }) => ({ kind, externalId })),
    });
  }

  join(inviteCode: string): Observable<EventDetails> {
    return this.http.post<EventDetails>(
      `/api/events/${encodeURIComponent(inviteCode)}/participants`,
      null,
    );
  }
}
