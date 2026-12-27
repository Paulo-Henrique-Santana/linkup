import { Component, input } from '@angular/core';

@Component({
  host: {
    class:
      'flex aspect-2/3 shrink-0 items-center justify-center overflow-hidden rounded-sm bg-surface-800 text-muted-color',
  },
  selector: 'app-item-poster',
  templateUrl: './item-poster.html',
})
export class ItemPoster {
  readonly imageUrl = input.required<string | null>();
}
