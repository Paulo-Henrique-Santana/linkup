import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { MenuItem } from 'primeng/api';
import { Avatar } from 'primeng/avatar';
import { ButtonDirective } from 'primeng/button';
import { Menu } from 'primeng/menu';
import { Message } from 'primeng/message';
import { Auth } from '../../core/auth/auth';

@Component({
  host: { class: 'flex min-h-dvh flex-col' },
  imports: [Avatar, ButtonDirective, Menu, Message, RouterLink, RouterOutlet],
  selector: 'app-logged-in-layout',
  templateUrl: './logged-in-layout.html',
})
export class LoggedInLayout {
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);

  private readonly loggingOut = signal(false);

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

  private logout(): void {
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
