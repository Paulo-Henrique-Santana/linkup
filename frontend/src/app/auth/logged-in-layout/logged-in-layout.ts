import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { MenuItem } from 'primeng/api';
import { ButtonDirective } from 'primeng/button';
import { Menu } from 'primeng/menu';
import { Message } from 'primeng/message';
import { Subscription } from 'rxjs';
import { Auth } from '../../core/auth/auth';
import { UserAvatar } from '../../shared/user-avatar/user-avatar';

@Component({
  host: {
    class: 'flex min-h-dvh flex-col',
    '(document:visibilitychange)': 'refreshUser()',
  },
  imports: [ButtonDirective, Menu, Message, RouterLink, RouterOutlet, UserAvatar],
  selector: 'app-logged-in-layout',
  templateUrl: './logged-in-layout.html',
})
export class LoggedInLayout {
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);

  private readonly loggingOut = signal(false);
  private userRefresh = Subscription.EMPTY;

  protected readonly user = this.auth.user;
  protected readonly logoutFailed = signal(false);
  protected readonly menuItems = computed<MenuItem[]>(() => [
    {
      label: 'Sair',
      icon: 'pi pi-sign-out',
      disabled: this.loggingOut(),
      command: () => this.logout(),
    },
  ]);

  protected refreshUser(): void {
    if (document.visibilityState === 'visible' && !this.loggingOut()) {
      this.userRefresh.unsubscribe();
      this.userRefresh = this.auth.loadUser().subscribe({ error: () => undefined });
    }
  }

  private logout(): void {
    this.userRefresh.unsubscribe();
    this.loggingOut.set(true);
    this.logoutFailed.set(false);
    this.auth.logout().subscribe({
      next: () => this.router.navigateByUrl('/login'),
      error: () => {
        this.loggingOut.set(false);
        this.logoutFailed.set(true);
      },
    });
  }
}
