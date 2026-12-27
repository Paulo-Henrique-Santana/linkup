import { httpResource } from '@angular/common/http';
import {
  afterRenderEffect,
  Component,
  computed,
  ElementRef,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { ButtonDirective } from 'primeng/button';
import { Skeleton } from 'primeng/skeleton';
import { CatalogItem, catalogItemKey, describeCatalogItem } from '../catalog-item';
import { ItemDetails } from '../item-details/item-details';
import { ItemPoster } from '../item-poster/item-poster';

@Component({
  host: { class: 'flex items-start gap-3' },
  imports: [ButtonDirective, ItemDetails, ItemPoster, Skeleton],
  selector: 'app-suggested-item',
  templateUrl: './suggested-item.html',
})
export class SuggestedItem {
  private readonly toggleButton = viewChild.required<ElementRef<HTMLElement>>('toggleButton');
  private readonly overview = viewChild<ElementRef<HTMLElement>>('overview');

  readonly item = input.required<CatalogItem>();
  readonly expanded = input.required<boolean>();
  readonly toggle = output<void>();
  readonly remove = output<void>();

  protected readonly description = computed(() => describeCatalogItem(this.item()));
  protected readonly detailsId = computed(() => `details-${catalogItemKey(this.item())}`);
  protected readonly overviewId = computed(() => `overview-${catalogItemKey(this.item())}`);

  protected readonly overviewExpanded = signal(false);
  protected readonly overviewTruncated = signal(false);

  protected readonly translation = httpResource<{ overview: string }>(() => {
    const item = this.item();
    return item.overviewInEnglish
      ? `/api/catalog/${item.kind}/${item.externalId}/translated-overview`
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

  constructor() {
    afterRenderEffect((onCleanup) => {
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

  focus(): void {
    const button = this.toggleButton().nativeElement;
    button.focus();
    button.scrollIntoView({ block: 'nearest' });
  }

  protected toggleOverview(): void {
    this.overviewExpanded.update((expanded) => !expanded);
  }
}
