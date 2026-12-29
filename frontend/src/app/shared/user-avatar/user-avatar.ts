import { Component, input, linkedSignal } from '@angular/core';
import { Avatar } from 'primeng/avatar';

@Component({
  host: { class: 'flex shrink-0' },
  imports: [Avatar],
  selector: 'app-user-avatar',
  templateUrl: './user-avatar.html',
})
export class UserAvatar {
  readonly avatarUrl = input.required<string | null>();

  protected readonly shownUrl = linkedSignal(() => this.avatarUrl());
}
