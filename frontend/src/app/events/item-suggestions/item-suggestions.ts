import { NgTemplateOutlet } from '@angular/common';
import {
  afterNextRender,
  Component,
  computed,
  inject,
  Injector,
  input,
  linkedSignal,
  model,
  signal,
  viewChild,
  viewChildren,
} from '@angular/core';
import { CatalogItem, catalogItemKey, eventTypeOf } from '../catalog-item';
import { CatalogSearch } from '../catalog-search/catalog-search';
import { EventType } from '../event-type';
import { SuggestedItem } from '../suggested-item/suggested-item';

const TEXTS: Record<EventType, { label: string; limitNotice: string }> = {
  WATCH: {
    label: 'O que você sugere assistir?',
    limitNotice: 'Para sugerir outro, remova um filme ou série da lista.',
  },
  PLAY: {
    label: 'O que você sugere jogar?',
    limitNotice: 'Para sugerir outro, remova um jogo da lista.',
  },
};

const LIMIT_PER_TYPE = 3;

interface Search {
  id: number;
  type: EventType;
}

@Component({
  imports: [CatalogSearch, NgTemplateOutlet, SuggestedItem],
  selector: 'app-item-suggestions',
  templateUrl: './item-suggestions.html',
})
export class ItemSuggestions {
  private readonly injector = inject(Injector);
  private readonly catalogSearch = viewChild(CatalogSearch);
  private readonly suggestedItems = viewChildren(SuggestedItem);

  readonly type = input.required<EventType>();
  readonly items = model<CatalogItem[]>([]);

  protected readonly keyOf = catalogItemKey;
  protected readonly limit = LIMIT_PER_TYPE;
  protected readonly texts = computed(() => TEXTS[this.type()]);
  protected readonly count = computed(
    () => this.items().filter((item) => eventTypeOf(item) === this.type()).length,
  );
  protected readonly limitReached = computed(() => this.count() >= LIMIT_PER_TYPE);

  protected readonly search = linkedSignal<EventType, Search>({
    source: this.type,
    computation: (type, previous) => ({ id: (previous?.value.id ?? 0) + 1, type }),
  });
  protected readonly expandedKey = signal<string | null>(null);

  protected add(item: CatalogItem): void {
    const key = catalogItemKey(item);
    if (this.items().some((suggested) => catalogItemKey(suggested) === key)) {
      return;
    }
    this.items.update((items) => [item, ...items]);
    this.expandedKey.set(key);
    this.search.update(({ id, type }) => ({ id: id + 1, type }));
    this.focusAfterRender(0);
  }

  protected remove(index: number): void {
    this.items.update((items) => items.filter((_, position) => position !== index));
    this.focusAfterRender(Math.min(index, this.items().length - 1));
  }

  protected toggle(index: number): void {
    const key = catalogItemKey(this.items()[index]);
    this.expandedKey.update((expandedKey) => (expandedKey === key ? null : key));
    this.focusAfterRender(index);
  }

  private focusAfterRender(index: number): void {
    afterNextRender(() => (this.suggestedItems()[index] ?? this.catalogSearch())?.focus(), {
      injector: this.injector,
    });
  }
}
