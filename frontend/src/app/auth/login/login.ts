import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { ButtonDirective } from 'primeng/button';
import { Message } from 'primeng/message';

@Component({
  imports: [ButtonDirective, Message],
  selector: 'app-login',
  templateUrl: './login.html',
})
export class Login {
  protected readonly discordLoginUrl = '/api/oauth2/authorization/discord';

  protected readonly failed = inject(ActivatedRoute).snapshot.queryParamMap.has('error');
}
