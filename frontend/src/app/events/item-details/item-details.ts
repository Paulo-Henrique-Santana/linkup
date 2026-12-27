import { httpResource } from '@angular/common/http';
import { Component, computed, ElementRef, inject, input } from '@angular/core';
import { ButtonDirective } from 'primeng/button';
import { Skeleton } from 'primeng/skeleton';
import { Tag } from 'primeng/tag';
import { Tooltip } from 'primeng/tooltip';
import { CatalogDetails } from '../catalog-details';
import { CatalogItem } from '../catalog-item';
import { toItemDetailsView } from './item-details-view';

@Component({
  host: { class: 'block outline-none', tabindex: '-1' },
  imports: [ButtonDirective, Skeleton, Tag, Tooltip],
  selector: 'app-item-details',
  templateUrl: './item-details.html',
})
export class ItemDetails {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;

  readonly item = input.required<CatalogItem>();

  protected readonly details = httpResource<CatalogDetails>(
    () => `/api/catalog/${this.item().kind}/${this.item().externalId}`,
  );

  protected readonly view = computed(() =>
    this.details.hasValue() ? toItemDetailsView(this.details.value()) : null,
  );

  readonly empty = computed(() => {
    const view = this.view();
    return (
      !!view &&
      !view.facts &&
      !view.rating &&
      !view.tags.length &&
      !view.portuguese &&
      !view.trailerUrl &&
      !view.storeLinks.length
    );
  });

  protected readonly status = computed(() => {
    if (this.details.isLoading()) {
      return 'Carregando detalhes...';
    }
    return this.details.hasValue() ? 'Detalhes carregados' : '';
  });

  protected retry(): void {
    this.details.reload();
    this.host.focus();
  }
}
