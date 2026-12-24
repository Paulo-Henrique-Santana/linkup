import { NgTemplateOutlet } from '@angular/common';
import { httpResource } from '@angular/common/http';
import {
  afterNextRender,
  afterRenderEffect,
  Component,
  computed,
  ElementRef,
  inject,
  Injector,
  input,
  linkedSignal,
  model,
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
import { ButtonDirective } from 'primeng/button';
import { Skeleton } from 'primeng/skeleton';
import { CatalogItem, CatalogItemKind } from '../catalog-item';
import { EventType } from '../event-type';
import { ItemDetails } from '../item-details/item-details';

const FIELD_TEXTS: Record<EventType, { label: string; placeholder: string }> = {
  WATCH: { label: 'O que vocês vão assistir?', placeholder: 'Busque um filme, série ou anime' },
  PLAY: { label: 'O que vocês vão jogar?', placeholder: 'Busque um jogo' },
};

const KIND_LABELS: Record<CatalogItemKind, string> = {
  MOVIE: 'Filme',
  SERIES: 'Série',
  GAME: 'Jogo',
};

@Component({
  imports: [AutoComplete, ButtonDirective, FormsModule, ItemDetails, NgTemplateOutlet, Skeleton],
  selector: 'app-catalog-search',
  templateUrl: './catalog-search.html',
})
export class CatalogSearch {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  private readonly injector = inject(Injector);
  private readonly autocomplete = viewChild(AutoComplete);
  private readonly overview = viewChild<ElementRef<HTMLElement>>('overview');

  readonly type = input.required<EventType>();
  readonly selected = model<CatalogItem | null>(null);

  protected readonly minQueryLength = 2;
  protected readonly text = signal<string | CatalogItem>('');
  protected readonly fieldTexts = computed(() => FIELD_TEXTS[this.type()]);

  protected readonly overviewExpanded = linkedSignal({
    source: this.selected,
    computation: () => false,
  });
  protected readonly overviewTruncated = linkedSignal({
    source: this.selected,
    computation: () => false,
  });

  protected readonly translation = httpResource<{ overview: string }>(() => {
    const item = this.selected();
    return item?.kind === 'GAME' && item.overview
      ? `/api/catalog/GAME/${item.externalId}/translated-overview`
      : undefined;
  });

  protected readonly translationStatus = computed(() => {
    if (this.translation.isLoading()) {
      return 'Traduzindo a descrição...';
    }
    if (this.translation.error()) {
      return 'Descrição disponível só em inglês';
    }
    return this.translation.hasValue() ? 'Descrição traduzida' : '';
  });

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
    return count === 1 ? '1 resultado' : `${count} resultados`;
  });

  constructor() {
    inject(Renderer2).listen(this.host, 'keydown', (event) => this.handleKeydown(event), {
      capture: true,
    });
    afterRenderEffect(() => {
      this.suggestions();
      this.autocomplete()?.overlayViewChild()?.alignOverlay();
    });
    afterRenderEffect((onCleanup) => {
      this.selected();
      const overview = this.overview()?.nativeElement;
      if (!overview || this.overviewExpanded()) {
        return;
      }
      const observer = new ResizeObserver(() =>
        this.overviewTruncated.set(overview.scrollHeight > overview.clientHeight),
      );
      observer.observe(overview);
      onCleanup(() => observer.disconnect());
    });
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
    this.selected.set(event.value);
    this.focusAfterRender('#catalog-change');
  }

  protected change(): void {
    this.selected.set(null);
    this.text.set('');
    this.query.set('');
    this.focusAfterRender('input');
  }

  protected toggleOverview(): void {
    this.overviewExpanded.update((expanded) => !expanded);
  }

  protected describe(item: CatalogItem): string {
    const kind = KIND_LABELS[item.kind];
    return item.releaseYear ? `${kind} · ${item.releaseYear}` : kind;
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

  private focusAfterRender(selector: string): void {
    afterNextRender(() => this.host.querySelector<HTMLElement>(selector)?.focus(), {
      injector: this.injector,
    });
  }
}
