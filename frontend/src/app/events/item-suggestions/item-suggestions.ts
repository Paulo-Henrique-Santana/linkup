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
import { EVENT_TYPE_ICONS, EventType } from '../event-type';
import { SuggestedItem } from '../suggested-item/suggested-item';

const TEXTS: Record<EventType, { label: string; groupLabel: string; limitNotice: string }> = {
  WATCH: {
    label: 'O que você sugere assistir?',
    groupLabel: 'Para assistir',
    limitNotice: 'Para sugerir outro, remova um filme ou série da lista.',
  },
  PLAY: {
    label: 'O que você sugere jogar?',
    groupLabel: 'Para jogar',
    limitNotice: 'Para sugerir outro, remova um jogo da lista.',
  },
};

const LIMIT_PER_TYPE = 3;

interface Search {
  id: number;
  type: EventType;
}

interface SuggestionGroup {
  type: EventType;
  label: string;
  icon: string;
  items: CatalogItem[];
}

@Component({
  imports: [CatalogSearch, SuggestedItem],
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
  protected readonly groups = computed<SuggestionGroup[]>(() => {
    const types: EventType[] = this.type() === 'WATCH' ? ['WATCH', 'PLAY'] : ['PLAY', 'WATCH'];
    return types
      .map((type) => ({
        type,
        label: TEXTS[type].groupLabel,
        icon: EVENT_TYPE_ICONS[type],
        items: this.items().filter((item) => eventTypeOf(item) === type),
      }))
      .filter(({ items }) => items.length > 0);
  });
  protected readonly limitReached = computed(() =>
    this.groups().some(({ type, items }) => type === this.type() && items.length >= LIMIT_PER_TYPE),
  );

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
    this.focusAfterRender(item);
  }

  protected remove(item: CatalogItem): void {
    const shown = this.groups().flatMap(({ items }) => items);
    const index = shown.indexOf(item);
    const neighbors = [shown[index + 1], shown[index - 1]].filter(Boolean);
    const next =
      neighbors.find((neighbor) => eventTypeOf(neighbor) === eventTypeOf(item)) ?? neighbors[0];
    this.items.update((items) => items.filter((suggested) => suggested !== item));
    this.focusAfterRender(next);
  }

  protected toggle(item: CatalogItem): void {
    const key = catalogItemKey(item);
    this.expandedKey.update((expandedKey) => (expandedKey === key ? null : key));
    this.focusAfterRender(item);
  }

  private focusAfterRender(item?: CatalogItem): void {
    afterNextRender(
      () => {
        const suggestedItem = this.suggestedItems().find((suggested) => suggested.item() === item);
        (suggestedItem ?? this.catalogSearch())?.focus();
      },
      { injector: this.injector },
    );
  }
}
