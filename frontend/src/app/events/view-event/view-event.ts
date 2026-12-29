import { HttpErrorResponse } from '@angular/common/http';
import {
  afterRenderEffect,
  Component,
  computed,
  ElementRef,
  inject,
  input,
  viewChild,
} from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { ButtonDirective } from 'primeng/button';
import { Card } from 'primeng/card';
import { Message } from 'primeng/message';
import { Skeleton } from 'primeng/skeleton';
import { UserAvatar } from '../../shared/user-avatar/user-avatar';
import { catalogItemKey, describeCatalogItem, eventTypeOf } from '../catalog-item';
import { EventItem } from '../event-details';
import { EVENT_TYPE_GROUP_LABELS, EVENT_TYPE_ICONS, EventType } from '../event-type';
import { Events } from '../events';
import { InviteLink } from '../invite-link/invite-link';
import { ItemPoster } from '../item-poster/item-poster';

interface ItemGroup {
  type: EventType;
  label: string;
  icon: string;
  items: EventItem[];
}

const EVENT_TYPES: EventType[] = ['WATCH', 'PLAY'];

const NOT_FOUND_STATUSES = [400, 404];

const DATE_FORMAT: Intl.DateTimeFormatOptions = { dateStyle: 'full', timeZone: 'UTC' };

@Component({
  imports: [ButtonDirective, Card, InviteLink, ItemPoster, Message, Skeleton, UserAvatar],
  selector: 'app-view-event',
  templateUrl: './view-event.html',
})
export class ViewEvent {
  private readonly events = inject(Events);
  private readonly heading = viewChild<ElementRef<HTMLElement>>('heading');

  readonly inviteCode = input.required<string>();

  protected readonly keyOf = catalogItemKey;
  protected readonly describe = describeCatalogItem;

  protected readonly event = rxResource({
    params: () => this.inviteCode(),
    stream: ({ params: inviteCode }) => this.events.join(inviteCode),
  });

  protected readonly notFound = computed(() => {
    const error = this.event.error();
    return error instanceof HttpErrorResponse && NOT_FOUND_STATUSES.includes(error.status);
  });

  protected readonly date = computed(() =>
    this.event.hasValue()
      ? new Date(this.event.value().date).toLocaleDateString('pt-BR', DATE_FORMAT)
      : '',
  );

  protected readonly itemGroups = computed<ItemGroup[]>(() => {
    const items = this.event.hasValue() ? this.event.value().suggestedItems : [];
    return EVENT_TYPES.map((type) => ({
      type,
      label: EVENT_TYPE_GROUP_LABELS[type],
      icon: EVENT_TYPE_ICONS[type],
      items: items.filter((item) => eventTypeOf(item) === type),
    })).filter((group) => group.items.length > 0);
  });

  constructor() {
    afterRenderEffect(() => this.heading()?.nativeElement.focus());
  }
}
