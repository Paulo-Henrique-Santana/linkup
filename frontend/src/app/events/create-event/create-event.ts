import {
  Component,
  computed,
  effect,
  linkedSignal,
  signal,
  untracked,
  viewChild,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Card } from 'primeng/card';
import { DatePicker } from 'primeng/datepicker';
import { Select } from 'primeng/select';
import { SelectButton } from 'primeng/selectbutton';
import { interval, map } from 'rxjs';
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

const CLOCK_REFRESH_MS = 1_000;

const currentMinute = () => {
  const now = new Date();
  now.setSeconds(0, 0);
  return now;
};

const startOfDay = (date: Date) => new Date(date.getFullYear(), date.getMonth(), date.getDate());

const isSameTime = (a: Date, b: Date) => a.getTime() === b.getTime();

const ANY_TIME_LABEL = 'Qualquer horário';

const HALF_HOURS = Array.from({ length: 48 }, (_, index) => {
  const hour = String(Math.floor(index / 2)).padStart(2, '0');
  return `${hour}:${index % 2 === 0 ? '00' : '30'}`;
});

@Component({
  imports: [Card, CatalogSearch, DatePicker, FormsModule, Select, SelectButton],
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

  private readonly now = toSignal(interval(CLOCK_REFRESH_MS).pipe(map(currentMinute)), {
    initialValue: currentMinute(),
    equal: isSameTime,
  });

  protected readonly today = computed(() => startOfDay(this.now()), { equal: isSameTime });

  protected readonly date = linkedSignal<Date, Date>({
    source: this.today,
    computation: (today, previous) => (previous && previous.value > today ? previous.value : today),
  });

  private readonly availableTimes = computed(
    () => {
      if (!isSameTime(this.date(), this.today())) {
        return HALF_HOURS;
      }
      const currentTime = this.now().toTimeString().slice(0, 5);
      return HALF_HOURS.filter((time) => time >= currentTime);
    },
    { equal: (a, b) => a.length === b.length },
  );

  protected readonly anyTimeLabel = ANY_TIME_LABEL;
  protected readonly timeOptions = computed<TimeOption[]>(() => [
    { value: null, label: ANY_TIME_LABEL },
    ...this.availableTimes().map((time) => ({ value: time, label: time })),
  ]);

  protected readonly time = linkedSignal<string[], string | null>({
    source: this.availableTimes,
    computation: (times, previous) =>
      previous?.value && times.includes(previous.value) ? previous.value : null,
  });

  private readonly timeSelect = viewChild(Select);

  constructor() {
    effect(() => {
      this.availableTimes();
      untracked(this.timeSelect)?.hide();
    });
  }
}
