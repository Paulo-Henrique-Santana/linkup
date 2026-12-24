import { httpResource } from '@angular/common/http';
import { Component, computed, ElementRef, inject, input } from '@angular/core';
import { ButtonDirective } from 'primeng/button';
import { Skeleton } from 'primeng/skeleton';
import { Tag } from 'primeng/tag';
import { CatalogDetails, CatalogSeriesStatus } from '../catalog-details';
import { CatalogItem } from '../catalog-item';

const STATUS_LABELS: Record<CatalogSeriesStatus, string> = {
  PLANNED: 'Planejada',
  IN_PRODUCTION: 'Em produção',
  AIRING: 'Em exibição',
  ENDED: 'Finalizada',
  CANCELED: 'Cancelada',
};

const RATING_FORMAT = new Intl.NumberFormat('pt-BR', {
  minimumFractionDigits: 1,
  maximumFractionDigits: 1,
});

const COUNT_FORMAT = new Intl.NumberFormat('pt-BR');

@Component({
  host: { class: 'block outline-none', tabindex: '-1' },
  imports: [ButtonDirective, Skeleton, Tag],
  selector: 'app-watch-details',
  templateUrl: './watch-details.html',
})
export class WatchDetails {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;

  readonly item = input.required<CatalogItem>();

  protected readonly details = httpResource<CatalogDetails>(
    () => `/api/catalog/${this.item().kind}/${this.item().externalId}`,
  );

  protected readonly view = computed(() => {
    if (!this.details.hasValue()) {
      return null;
    }
    const details = this.details.value();
    return {
      rating: details.rating === null ? null : RATING_FORMAT.format(details.rating),
      votes: count(details.ratingCount, 'voto', 'votos'),
      facts: [
        details.runtimeMinutes && duration(details.runtimeMinutes),
        details.seasonCount && count(details.seasonCount, 'temporada', 'temporadas'),
        details.episodeCount && count(details.episodeCount, 'episódio', 'episódios'),
        details.seriesStatus && STATUS_LABELS[details.seriesStatus],
      ]
        .filter(Boolean)
        .join(' · '),
      genres: details.genres,
      trailerUrl: details.trailerUrl,
    };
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

function count(value: number, singular: string, plural: string): string {
  return `${COUNT_FORMAT.format(value)} ${value === 1 ? singular : plural}`;
}

function duration(minutes: number): string {
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;
  return [hours && `${hours}h`, rest && `${rest}min`].filter(Boolean).join(' ');
}
