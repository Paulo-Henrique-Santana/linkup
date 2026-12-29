import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { Message } from 'primeng/message';

@Component({
  imports: [ButtonDirective, Message],
  selector: 'app-login',
  templateUrl: './login.html',
  host: { '(window:pageshow)': 'recheckSession($event)' },
})
export class Login {
  private readonly router = inject(Router);

  private readonly queryParams = toSignal(inject(ActivatedRoute).queryParamMap, {
    requireSync: true,
  });

  protected readonly discordLoginUrl = computed(() => this.loginUrl('discord'));
  protected readonly googleLoginUrl = computed(() => this.loginUrl('google'));

  protected readonly errorMessage = computed(() => describeError(this.queryParams().get('error')));

  protected recheckSession(event: PageTransitionEvent): void {
    if (event.persisted) {
      this.router.navigateByUrl(this.router.url, {
        onSameUrlNavigation: 'reload',
        replaceUrl: true,
      });
    }
  }

  private loginUrl(provider: 'discord' | 'google'): string {
    const url = `/api/oauth2/authorization/${provider}`;
    const returnUrl = this.queryParams().get('returnUrl');
    return returnUrl ? `${url}?returnUrl=${encodeURIComponent(returnUrl)}` : url;
  }
}

function describeError(error: string | null): string | null {
  switch (error) {
    case null:
      return null;
    case 'session-expired':
      return 'Sua sessão expirou. Entre de novo.';
    case 'unavailable':
      return 'Não foi possível acessar o Linkup agora. Tente de novo em instantes.';
    default:
      return 'Não foi possível entrar. Tente de novo.';
  }
}
