import { Component, computed, effect, ElementRef, input, signal, viewChild } from '@angular/core';
import { ButtonDirective } from 'primeng/button';
import { InputGroup } from 'primeng/inputgroup';
import { InputText } from 'primeng/inputtext';
import { Message } from 'primeng/message';

const COPIED_NOTICE_MS = 2_000;

@Component({
  imports: [ButtonDirective, InputGroup, InputText, Message],
  selector: 'app-invite-link',
  templateUrl: './invite-link.html',
})
export class InviteLink {
  private readonly field = viewChild.required<ElementRef<HTMLInputElement>>('field');

  readonly inviteCode = input.required<string>();

  protected readonly link = computed(() => `${location.origin}/events/${this.inviteCode()}`);
  protected readonly copied = signal(false);
  protected readonly copyFailed = signal(false);

  constructor() {
    effect((onCleanup) => {
      if (this.copied()) {
        const timer = setTimeout(() => this.copied.set(false), COPIED_NOTICE_MS);
        onCleanup(() => clearTimeout(timer));
      }
    });
  }

  protected async copy(): Promise<void> {
    try {
      await navigator.clipboard.writeText(this.link());
      this.copied.set(true);
      this.copyFailed.set(false);
    } catch {
      const field = this.field().nativeElement;
      field.focus();
      field.select();
      this.copyFailed.set(true);
    }
  }
}
