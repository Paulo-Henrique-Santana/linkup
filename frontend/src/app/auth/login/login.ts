import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { Message } from 'primeng/message';
import { map } from 'rxjs';

@Component({
  imports: [ButtonDirective, Message],
  selector: 'app-login',
  templateUrl: './login.html',
})
export class Login {
  protected readonly discordLoginUrl = '/api/oauth2/authorization/discord';

  protected readonly errorMessage = toSignal(
    inject(ActivatedRoute).queryParamMap.pipe(map((params) => describeError(params.get('error')))),
  );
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
      return 'Não foi possível entrar com o Discord. Tente de novo.';
  }
}
