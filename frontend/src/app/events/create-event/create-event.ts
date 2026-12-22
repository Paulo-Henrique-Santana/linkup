import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Card } from 'primeng/card';
import { SelectButton } from 'primeng/selectbutton';
import { EventType } from '../event-type';

interface EventTypeOption {
  value: EventType;
  label: string;
  icon: string;
}

@Component({
  imports: [Card, FormsModule, SelectButton],
  selector: 'app-create-event',
  templateUrl: './create-event.html',
})
export class CreateEvent {
  protected readonly typeOptions: EventTypeOption[] = [
    { value: 'WATCH', label: 'Assistir', icon: 'pi pi-video' },
    { value: 'PLAY', label: 'Jogar', icon: 'pi pi-trophy' },
  ];

  protected readonly type = signal<EventType | null>(null);
}
