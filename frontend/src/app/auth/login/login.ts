import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { Message } from 'primeng/message';
import { map } from 'rxjs';

@Component({
  imports: [ButtonDirective, Message],
  selector: 'app-login',
  templateUrl: './login.html',
  host: { '(window:pageshow)': 'recheckSession($event)' },
})
export class Login {
  private readonly router = inject(Router);

  protected readonly discordLoginUrl = '/api/oauth2/authorization/discord';
  protected readonly googleLoginUrl = '/api/oauth2/authorization/google';

  protected readonly errorMessage = toSignal(
    inject(ActivatedRoute).queryParamMap.pipe(map((params) => describeError(params.get('error')))),
  );

  protected recheckSession(event: PageTransitionEvent): void {
    if (event.persisted) {
      this.router.navigateByUrl(this.router.url, {
        onSameUrlNavigation: 'reload',
        replaceUrl: true,
      });
    }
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
