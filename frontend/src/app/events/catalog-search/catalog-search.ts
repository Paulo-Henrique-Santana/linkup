import { httpResource } from '@angular/common/http';
import {
  afterRenderEffect,
  Component,
  computed,
  ElementRef,
  inject,
  input,
  output,
  Renderer2,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  AutoComplete,
  AutoCompleteCompleteEvent,
  AutoCompleteSelectEvent,
} from 'primeng/autocomplete';
import { CatalogItem, catalogItemKey, describeCatalogItem } from '../catalog-item';
import { EventType } from '../event-type';
import { ItemPoster } from '../item-poster/item-poster';

const PLACEHOLDERS: Record<EventType, string> = {
  WATCH: 'Busque um filme, série ou anime',
  PLAY: 'Busque um jogo',
};

@Component({
  imports: [AutoComplete, FormsModule, ItemPoster],
  selector: 'app-catalog-search',
  templateUrl: './catalog-search.html',
})
export class CatalogSearch {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  private readonly autocomplete = viewChild(AutoComplete);

  readonly type = input.required<EventType>();
  readonly chosen = input<CatalogItem[]>([]);
  readonly itemSelect = output<CatalogItem>();

  protected readonly minQueryLength = 2;
  protected readonly text = signal<string | CatalogItem>('');
  protected readonly placeholder = computed(() => PLACEHOLDERS[this.type()]);

  private readonly chosenKeys = computed(() => new Set(this.chosen().map(catalogItemKey)));

  private readonly query = signal('');

  private readonly results = httpResource<CatalogItem[]>(
    () =>
      this.query()
        ? { url: '/api/catalog', params: { type: this.type(), query: this.query() } }
        : undefined,
    { defaultValue: [] },
  );

  protected readonly suggestions = computed(() =>
    this.results.hasValue() ? this.results.value() : [],
  );

  protected readonly emptyMessage = computed(() => {
    if (this.results.isLoading()) {
      return 'Buscando...';
    }
    return this.results.error()
      ? 'Não foi possível buscar agora. Tente de novo em instantes.'
      : 'Nenhum resultado encontrado';
  });

  protected readonly status = computed(() => {
    const count = this.suggestions().length;
    if (count === 0) {
      return this.emptyMessage();
    }
    const results = count === 1 ? '1 resultado' : `${count} resultados`;
    const chosenCount = this.suggestions().filter(this.isChosen).length;
    if (chosenCount === 0) {
      return results;
    }
    return `${results}, ${chosenCount} já ${chosenCount === 1 ? 'sugerido' : 'sugeridos'}`;
  });

  constructor() {
    inject(Renderer2).listen(this.host, 'keydown', (event) => this.handleKeydown(event), {
      capture: true,
    });
    afterRenderEffect(() => {
      this.suggestions();
      this.autocomplete()?.overlayViewChild()?.alignOverlay();
    });
  }

  focus(): void {
    this.host.querySelector('input')?.focus();
  }

  protected search(event: AutoCompleteCompleteEvent): void {
    const query = event.query.trim();
    if (query === this.query() && this.results.error()) {
      this.results.reload();
      return;
    }
    this.query.set(query);
  }

  protected select(event: AutoCompleteSelectEvent): void {
    if (!this.isChosen(event.value)) {
      this.itemSelect.emit(event.value);
    }
  }

  protected readonly isChosen = (item: CatalogItem): boolean =>
    this.chosenKeys().has(catalogItemKey(item));

  protected describe(item: CatalogItem): string {
    const description = describeCatalogItem(item);
    return this.isChosen(item) ? `${description} · Já sugerido` : description;
  }

  protected readonly optionLabel = (item: CatalogItem): string =>
    `${item.title}, ${this.describe(item)}`;

  private handleKeydown(event: KeyboardEvent): void {
    const autocomplete = this.autocomplete();
    if (!autocomplete || !(event.target instanceof HTMLInputElement)) {
      return;
    }
    const open = autocomplete.overlayVisible();
    const submits = event.key === 'Enter' && !(open && autocomplete.focusedOptionIndex() !== -1);
    const reopens = event.key === 'ArrowDown' && !open;
    if (!submits && !reopens) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    if (event.target.value.trim().length >= this.minQueryLength) {
      autocomplete.search(event, event.target.value, 'input');
    }
  }
}
