export type EventType = 'WATCH' | 'PLAY';

export const EVENT_TYPE_GROUP_LABELS: Record<EventType, string> = {
  WATCH: 'Para assistir',
  PLAY: 'Para jogar',
};

export const EVENT_TYPE_ICONS: Record<EventType, string> = {
  WATCH: 'pi pi-video',
  PLAY: 'pi pi-trophy',
};
