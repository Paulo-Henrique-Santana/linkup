import { Component, linkedSignal, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Card } from 'primeng/card';
import { SelectButton } from 'primeng/selectbutton';
import { CatalogItem } from '../catalog-item';
import { CatalogSearch } from '../catalog-search/catalog-search';
import { EventType } from '../event-type';

interface EventTypeOption {
  value: EventType;
  label: string;
  icon: string;
}

@Component({
  imports: [Card, CatalogSearch, FormsModule, SelectButton],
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
}
