import { CatalogItem } from './catalog-item';

export interface EventParticipant {
  name: string;
  avatarUrl: string | null;
}

export interface EventItem extends Pick<
  CatalogItem,
  'kind' | 'externalId' | 'title' | 'releaseYear' | 'imageUrl'
> {
  suggestedBy: string;
}

export interface EventTime {
  time: string;
  suggestedBy: string;
}

export interface EventDetails {
  date: string;
  createdByCurrentUser: boolean;
  participants: EventParticipant[];
  suggestedItems: EventItem[];
  suggestedTimes: EventTime[];
}
