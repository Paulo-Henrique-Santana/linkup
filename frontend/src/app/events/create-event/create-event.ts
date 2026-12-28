import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  afterRenderEffect,
  Component,
  computed,
  effect,
  ElementRef,
  inject,
  linkedSignal,
  signal,
  untracked,
  viewChild,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ButtonDirective } from 'primeng/button';
import { Card } from 'primeng/card';
import { DatePicker } from 'primeng/datepicker';
import { Message } from 'primeng/message';
import { Select } from 'primeng/select';
import { SelectButton } from 'primeng/selectbutton';
import { interval, map } from 'rxjs';
import { CatalogItem } from '../catalog-item';
import { EVENT_TYPE_ICONS, EventType } from '../event-type';
import { Events } from '../events';
import { ItemSuggestions } from '../item-suggestions/item-suggestions';

interface EventTypeOption {
  value: EventType;
  label: string;
  icon: string;
}

const CLOCK_REFRESH_MS = 1_000;

const CREATION_ERROR = 'Não foi possível criar o evento. Tente de novo.';

const SUGGESTION_ERRORS: Partial<Record<number, string>> = {
  400: 'Uma das sugestões não está mais disponível. Remova-a e tente de novo.',
  503: 'Não foi possível consultar os filmes e jogos. Tente de novo em instantes ou remova as sugestões.',
};

const currentMinute = () => {
  const now = new Date();
  now.setSeconds(0, 0);
  return now;
};

const startOfDay = (date: Date) => new Date(date.getFullYear(), date.getMonth(), date.getDate());

const isSameTime = (a: Date, b: Date) => a.getTime() === b.getTime();

const HALF_HOURS = Array.from({ length: 48 }, (_, index) => {
  const hour = String(Math.floor(index / 2)).padStart(2, '0');
  return `${hour}:${index % 2 === 0 ? '00' : '30'}`;
});

@Component({
  imports: [
    ButtonDirective,
    Card,
    DatePicker,
    DatePipe,
    FormsModule,
    ItemSuggestions,
    Message,
    Select,
    SelectButton,
  ],
  selector: 'app-create-event',
  templateUrl: './create-event.html',
})
export class CreateEvent {
  private readonly events = inject(Events);

  protected readonly typeOptions: EventTypeOption[] = [
    { value: 'WATCH', label: 'Assistir', icon: EVENT_TYPE_ICONS.WATCH },
    { value: 'PLAY', label: 'Jogar', icon: EVENT_TYPE_ICONS.PLAY },
  ];

  protected readonly type = signal<EventType | null>(null);

  protected readonly suggestedItems = signal<CatalogItem[]>([]);

  private readonly now = toSignal(interval(CLOCK_REFRESH_MS).pipe(map(currentMinute)), {
    initialValue: currentMinute(),
    equal: isSameTime,
  });

  protected readonly today = computed(() => startOfDay(this.now()), { equal: isSameTime });

  protected readonly date = linkedSignal<Date, Date>({
    source: this.today,
    computation: (today, previous) => (previous && previous.value > today ? previous.value : today),
  });

  protected readonly availableTimes = computed(
    () => {
      if (!isSameTime(this.date(), this.today())) {
        return HALF_HOURS;
      }
      const currentTime = this.now().toTimeString().slice(0, 5);
      return HALF_HOURS.filter((time) => time >= currentTime);
    },
    { equal: (a, b) => a.length === b.length },
  );

  protected readonly time = linkedSignal<string[], string | null>({
    source: this.availableTimes,
    computation: (times, previous) =>
      previous?.value && times.includes(previous.value) ? previous.value : null,
  });

  protected readonly creating = signal(false);
  protected readonly creationError = signal<string | null>(null);
  protected readonly createdDate = signal<Date | null>(null);

  private readonly timeSelect = viewChild(Select);
  private readonly createdMessage = viewChild<unknown, ElementRef<HTMLElement>>('createdMessage', {
    read: ElementRef,
  });

  constructor() {
    afterRenderEffect(() => this.createdMessage()?.nativeElement.focus());
    effect(() => {
      this.availableTimes();
      untracked(this.timeSelect)?.hide();
    });
  }

  protected create(): void {
    if (this.creating()) {
      return;
    }
    const date = this.date();
    const suggestedItems = this.suggestedItems();
    this.creating.set(true);
    this.creationError.set(null);
    this.events.create({ date, suggestedTime: this.time(), suggestedItems }).subscribe({
      next: () => {
        this.creating.set(false);
        this.createdDate.set(date);
        this.reset();
      },
      error: ({ status }: HttpErrorResponse) => {
        this.creating.set(false);
        this.creationError.set(
          (suggestedItems.length > 0 && SUGGESTION_ERRORS[status]) || CREATION_ERROR,
        );
      },
    });
  }

  private reset(): void {
    this.type.set(null);
    this.suggestedItems.set([]);
    this.date.set(this.today());
    this.time.set(null);
  }
}
