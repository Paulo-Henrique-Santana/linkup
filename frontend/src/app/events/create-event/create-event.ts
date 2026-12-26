import { Component, linkedSignal, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Card } from 'primeng/card';
import { Select } from 'primeng/select';
import { SelectButton } from 'primeng/selectbutton';
import { CatalogItem } from '../catalog-item';
import { CatalogSearch } from '../catalog-search/catalog-search';
import { EventType } from '../event-type';

interface EventTypeOption {
  value: EventType;
  label: string;
  icon: string;
}

interface TimeOption {
  value: string | null;
  label: string;
}

const ANY_TIME_LABEL = 'Qualquer horário';

const HALF_HOURS = Array.from({ length: 48 }, (_, index) => {
  const hour = String(Math.floor(index / 2)).padStart(2, '0');
  return `${hour}:${index % 2 === 0 ? '00' : '30'}`;
});

@Component({
  imports: [Card, CatalogSearch, FormsModule, Select, SelectButton],
  selector: 'app-create-event',
  templateUrl: './create-event.html',
})
export class CreateEvent {
  protected readonly typeOptions: EventTypeOption[] = [
    { value: 'WATCH', label: 'Assistir', icon: 'pi pi-video' },
    { value: 'PLAY', label: 'Jogar', icon: 'pi pi-trophy' },
  ];

  protected readonly type = signal<EventType | null>(null);

  protected readonly catalogItem = linkedSignal<EventType | null, CatalogItem | null>({
    source: this.type,
    computation: () => null,
  });

  protected readonly anyTimeLabel = ANY_TIME_LABEL;
  protected readonly timeOptions: TimeOption[] = [
    { value: null, label: ANY_TIME_LABEL },
    ...HALF_HOURS.map((time) => ({ value: time, label: time })),
  ];

  protected readonly time = signal<string | null>(null);
}
