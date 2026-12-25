import { Component, inject, signal } from '@angular/core';
import { Router, RouterOutlet } from '@angular/router';
import { Avatar } from 'primeng/avatar';
import { ButtonDirective } from 'primeng/button';
import { Message } from 'primeng/message';
import { Auth } from '../../core/auth/auth';

@Component({
  imports: [Avatar, ButtonDirective, Message, RouterOutlet],
  selector: 'app-logged-in-layout',
  templateUrl: './logged-in-layout.html',
})
export class LoggedInLayout {
  private readonly auth = inject(Auth);
  private readonly router = inject(Router);

  protected readonly user = this.auth.user;
  protected readonly loggingOut = signal(false);
  protected readonly logoutFailed = signal(false);

  protected logout(): void {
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
