# Linkup

## Language conventions

| What | Language |
|---|---|
| Code: identifiers, comments, file and folder names | English |
| Commit messages, branch names, PR titles and descriptions | English |
| User-facing text in the frontend: labels, buttons, messages, errors, placeholders, page titles | Brazilian Portuguese (pt-BR) |

Keep the code in English and write only the text shown to the user in pt-BR:

```html
<button (click)="save()">Salvar</button>
```

## Code comments

Do not write comments in the code unless explicitly asked. This includes comments that explain what a line or a configuration does.

## Commits

Follow [Conventional Commits](https://www.conventionalcommits.org/): `<type>(<scope>): <description>`, in English and in the imperative mood (`add`, not `added`).

## Branches

GitHub Flow:

- `main` is always deployable. Do not commit directly to `main`.
- Create short-lived branches from `main` (`feature/<name>`, `fix/<name>`, `chore/<name>`) and merge them back through a pull request.

## Structure

- `frontend/`: Angular app.
- `backend/`: Spring Boot API.

## Frontend structure

Organize `frontend/src/app` by feature, not by file type:

```
src/app/
├── core/                # app-wide singletons: services, guards, interceptors (e.g. auth)
├── shared/              # reusable components, pipes and directives, without business logic
├── events/              # one folder per feature
│   ├── create-event/    # one folder per screen or component
│   └── event-type.ts    # types and services of the feature
├── app.routes.ts
└── app.config.ts
```

- Feature folders go directly in `app/`. Do not create a `features/` folder.
- Create `core/` and `shared/` only when there is something to put in them.
- Keep code in its feature folder. Move it to `shared/` only when a second feature needs it.

## Backend structure

Organize `backend/src/main/java/com/linkup` by feature, not by layer:

```
com/linkup/
├── config/                       # app-wide configuration (e.g. security)
├── shared/                       # code used by more than one feature, without business logic
├── catalog/                      # one package per feature
│   ├── CatalogController.java    # controller, service, repository, entities, DTOs and mapper together
│   ├── CatalogService.java
│   ├── CatalogSource.java        # interface implemented by each integration
│   ├── igdb/                     # one subpackage per external integration
│   └── tmdb/
├── event/
└── LinkupApplication.java
```

- Feature packages go directly in `com.linkup`. Do not create `controller/`, `service/` or `repository/` packages, neither at the root nor inside a feature.
- Create a subpackage only for an external integration or when the feature package grows too large.
- Create `config/` and `shared/` only when there is something to put in them.
- Classes are package-private by default. Make them `public` only when another package needs them.
- Controllers never return JPA entities, only DTOs.
- Tests go in the same package as the class they test, under `backend/src/test/java`.

## Frontend styling

The frontend uses only these two libraries for layout and visuals:

- **Tailwind CSS (v4)**: layout, spacing, typography and custom styling.
- **PrimeNG** with the **Aura** theme: UI components (forms, date picker, dialog, toast, table, rating, etc.).

Rules:

- Use a PrimeNG component when one exists, rather than building it from scratch. Adjust it with Tailwind classes.
- Style with Tailwind utility classes in the templates. Use component CSS files only for what Tailwind cannot express.
- For colors, use the theme utilities from `tailwindcss-primeui` (`bg-primary`, `text-color`, `text-muted-color`, `bg-surface-0`, etc.) instead of fixed colors, so the app follows the PrimeNG theme.
- For icons, use PrimeIcons (`<i class="pi pi-calendar"></i>`, or `icon="pi pi-check"` on PrimeNG components).
- Do not add other UI, CSS or icon libraries (Bootstrap, Angular Material, PrimeFlex, Font Awesome, etc.).

Configuration:

- `frontend/src/styles.css`: imports Tailwind, `tailwindcss-primeui` and PrimeIcons.
- `frontend/src/app/theme.ts`: `LinkupPreset`, the Aura preset with a violet primary color (the surface stays zinc).
- `frontend/src/index.html`: the app is dark only. The `app-dark` class on `<html>` matches the `darkModeSelector`, and `<body>` uses `bg-surface-950 text-color`. The `scroll-pt-32` class keeps focused elements from being hidden behind the sticky header. The header, its menu and the calendar of the event date cancel it for their own elements (`**:-scroll-mt-32`), otherwise focusing them scrolls the page, which also closes the menu.
- `frontend/src/app/app.config.ts`: `providePrimeNG` with `LinkupPreset`, `darkModeSelector: '.app-dark'` and `linkupTranslation`. PrimeNG styles go in the `primeng` CSS layer, so Tailwind utilities override them.
- `frontend/src/app/translation.ts`: `linkupTranslation`, the pt-BR translation from `primelocale`, which covers PrimeNG's built-in texts (date picker months and days, buttons, filters). `dayNamesMin` uses the short names (`Dom`, `Seg`), because the date picker tracks the week days by name and the single letters of pt-BR repeat.
- `frontend/src/app/primeui-license.local.ts`: PrimeUI license key, required by PrimeNG 22 (without it the app shows an "Invalid PrimeUI License" notice). It is git-ignored because the repository is public: never commit the key. It exports `primeUiLicense`, like `primeui-license.ts`, which is the fallback without a key. The `@app/primeui-license` path in `frontend/tsconfig.json` picks the local file first.
- `frontend/.postcssrc.json`: Tailwind PostCSS plugin.
- `frontend/.prettierrc`: `prettier-plugin-tailwindcss` sorts Tailwind classes on format.

## Backend

Java 25 (LTS), Spring Boot 4.2 and Maven (use the wrapper: `./mvnw`). Base package: `com.linkup`.

Libraries:

- **Spring Web MVC** and **Bean Validation**: REST API and request validation.
- **Spring Data JPA** (Hibernate) with **PostgreSQL**.
- **Flyway**: the only way to change the schema. Add migrations to `backend/src/main/resources/db/migration` (`V1__description.sql`, `V2__...`). Hibernate only validates the schema (`ddl-auto: validate`).
- **Lombok**: boilerplate in classes. Prefer Java records for DTOs.
- **MapStruct**: entity to DTO mapping. Mappers are Spring beans (`defaultComponentModel=spring`).
- **RestClient** and **Caffeine**: calls to the external APIs and in-memory cache of the searches.
- **Spring Security** (OAuth2 Client): login with Discord and Google.
- **springdoc-openapi**: API docs at `/api/swagger-ui.html` and `/api/v3/api-docs` (log in to the app first).
- **Spring Boot Actuator**: health check at `/api/actuator/health`.
- Tests: **JUnit 5**, **Mockito**, **AssertJ** and **Testcontainers** (PostgreSQL in Docker).

All backend routes are under `/api` (`server.servlet.context-path`). Map controllers without the prefix: `@RequestMapping("/events")` is served at `/api/events`.

The Angular dev server proxies `/api` to `http://localhost:8080` (`frontend/proxy.conf.json`), so the frontend calls the API with relative URLs (`/api/...`) and needs no CORS setup.

Login uses OAuth2 with [Discord](https://discord.com/developers/applications) (`identify` scope) or [Google](https://console.cloud.google.com/auth/clients) (`openid`, `profile` and `email` scopes), and a session cookie. There is no password login:

- The login screen (`/login`) is the initial route: `/` redirects to it. It links to `/api/oauth2/authorization/discord` and `/api/oauth2/authorization/google`. After the login the backend redirects to the screen in `returnUrl`, or to `/events/new` without one, on `linkup.frontend-url` (`FRONTEND_URL`, by default `http://localhost:4200`). When the login fails, it redirects to `/login?error`.
- `returnUrl` brings the user back to the screen they asked for, such as an invite. The `authGuard` opens `/login?returnUrl=<path>`, and the login links send it to the backend, where `LoginReturnUrl` keeps it in the session until another login starts. A failed login gives it back to `/login`, for the next attempt. The backend only accepts a path (starting with `/`) and appends it to `FRONTEND_URL`, so the login never redirects to another site.
- The `guestGuard` on `/login` redirects whoever is already logged in to `returnUrl`, or to `/events/new` without one. When the user cannot be loaded within 5 seconds, for whatever reason, the login screen opens normally. When the browser restores the screen from its back/forward cache, where guards do not run, `Login` repeats the navigation so that the guard runs again.
- `DiscordUserService` and `GoogleUserService` save the user in `app_user` on every login: the first one creates the account, and the next ones update the name and the avatar. When the user cannot be saved, the login fails. The email from Google is not saved: only the part before the `@` is used as the name when Google does not send one.
- The user is identified by the provider (`discord` or `google`) together with the ID on that provider (the Discord ID or the `sub` of Google). Controllers read both from `OAuth2AuthenticationToken`: `getAuthorizedClientRegistrationId()` and `getName()`. Never identify the user by `getName()` alone.
- The accounts of the two providers are not linked: whoever logs in with both has two users.
- The authorization URI of Discord has `prompt=none`, so it asks for the authorization only on the first login. On the next ones its page still loads for a moment, but redirects by itself.
- The redirect URIs registered on Discord and Google use the frontend address, because of the proxy: `http://localhost:4200/api/login/oauth2/code/discord` and `http://localhost:4200/api/login/oauth2/code/google`.
- `DISCORD_CLIENT_ID`, `DISCORD_CLIENT_SECRET`, `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` go in `backend/.env`. Keep `not-configured` while you do not have them: the app starts, but nobody can log in with that provider. Without any provider, only the login screen and the health check work. A blank ID stops the startup, and a blank secret only makes the login fail.
- Keep only the `openid`, `profile` and `email` scopes on Google. With any other scope, an app in the "Testing" status only accepts the test users registered in the Google Cloud console.
- `UserAvatar` (in `shared/`) shows every avatar, or an icon when the picture does not load, which happens with old ones, because the saved URL is only updated on login. It has `referrerpolicy="no-referrer"`, because Google can refuse to serve the picture when the request has a `Referer`.
- Every route requires the login, except the login itself and the health check. Without a session the API returns 401 and never redirects.
- `GET /api/users/me` returns the name and the avatar of the logged-in user. `POST /api/logout` ends the session and returns 204.
- The CSRF protection is on: `POST`, `PUT`, `PATCH` and `DELETE` return 403 without a CSRF token (401 when there is no session either). The token is in the `XSRF-TOKEN` cookie, and Angular's `HttpClient` sends it back in a header by itself. The cookie path is `/`, not `/api`, otherwise the frontend cannot read it.
- In the frontend, the screens that require the login are children of the `LoggedInLayout` route in `app.routes.ts`, which has the `authGuard` and shows the sticky header with the brand and the user menu (name and logout), and the footer with the credits. When the session expires, the `authInterceptor` opens `/login?error=session-expired`, also with the `returnUrl`.
- The tabs share the session cookie, so logging in with another account in one tab changes the account of all of them. `LoggedInLayout` loads the user again whenever its tab becomes visible, so that the header shows the current account. Without a session (401), the `authInterceptor` opens the login screen. On other failures, the header keeps the previous user.
- `@WebMvcTest` tests need `@Import(SecurityConfig.class)` and `@WithMockUser`, plus `with(csrf())` on writes. When the controller reads the `OAuth2AuthenticationToken`, replace `@WithMockUser` with `with(authentication(...))`, as in `UserControllerTests`.

Events:

- `POST /api/events` creates an event on the chosen date, with the logged-in user as the creator and the `VOTING` status. The next statuses are `SCHEDULED` and `COMPLETED`.
- Each event has a random `invite_code` (UUID), and its link is `/events/{inviteCode}` on the frontend. Knowing the link is what gives access to the event, so never replace the code with the ID, which is sequential.
- Whoever opens the link becomes a participant, without a confirmation: the event screen calls `POST /api/events/{inviteCode}/participants`, which adds the logged-in user only once and returns the event. The creator is a participant from the start. An unknown code returns 404 and a malformed one returns 400, and the screen shows both as an event that was not found.
- After creating the event, the creator goes to the event screen, which shows the link to copy only to them.
- The event screen shows the suggested times as they were saved, without a time zone.
- The date is a day without a time zone. The frontend sends the local day of the user (`yyyy-MM-dd`, never from `toISOString()`) and is the one that blocks past days. The backend does not know the time zone of the user, so it only rejects a day that has passed in every time zone (UTC-12). Never compare it with the current day of the server.
- The time on the create event screen is an optional suggestion of the creator, which goes to the vote. There is no "any time" option. A time always belongs to the day of the event: 00:30 on a Friday event is the night from Thursday to Friday.
- The backend does not check whether the suggested time has passed: only the frontend blocks it.
- What the creator suggests is saved with the event, but is not part of it: the items go in `suggested_item` and the time in `suggested_time`, both with who suggested them. Each person can suggest up to 3 items to watch, 3 to play and 1 time. The same item or time appears only once per event.
- The frontend sends only the kind and the ID of each item. The backend reads the title, the release year and the image from the catalog and never accepts them from the client, because the other participants will see them. An item that is not in the catalog returns 400 and an unavailable catalog returns 503, and nothing is saved.
- Nothing refreshes the saved titles and images yet, and TMDB requires it within 6 months.

External APIs, used to search for what the group will watch or play:

| Event type | API | Notes |
|---|---|---|
| `WATCH` | [TMDB](https://developer.themoviedb.org/docs/getting-started) | Movies, series and anime. Request `language=pt-BR`; there is no language fallback, so request `en-US` when the overview is empty. The video filter needs the full code (`pt-BR`; `pt` returns only videos from Portugal), and some series genres have no translation. About 40 requests per second. Refresh stored data within 6 months (IDs can be kept). |
| `PLAY` | [IGDB](https://api-docs.igdb.com/) | Games. Text is in English only. OAuth client credentials from Twitch. 4 requests per second and up to 8 open requests. `search` matches whole words and alternative names only, so a second request matches the start of the words in `slug` and `name`. |

The overviews that exist only in English (all the games, and the movies and series without a pt-BR overview on TMDB) are translated to pt-BR with [Azure AI Translator](https://learn.microsoft.com/en-us/azure/ai-services/translator/text-translation/2026-06-06/translate-api), on the free F0 tier (2 million characters per month):

- The search marks these items with `overviewInEnglish`, and the frontend asks for the translation only of the ones the user suggests.
- `/api/catalog/{kind}/{id}/translated-overview` reads the text from TMDB or IGDB by ID and never accepts text from the client, so it cannot be used as an open translator. It returns 404 when there is nothing to translate, such as a movie with a pt-BR overview.
- Each text is translated once and saved in `catalog_translation`, identified by the hash of the original text. A changed overview is translated again. Every translation request first deletes the translations older than 5 months, because TMDB does not allow keeping its data for more than 6. There is no scheduled cleanup.
- When the translation fails (no key, used quota, timeout), nothing is saved and the frontend shows the original text in English.

Rules for all external APIs:

- Call them only from the backend. The frontend uses our own `/api` routes.
- Never commit the credentials: the repository is public. Locally they go in `backend/.env` (git-ignored; copy it from `backend/.env.example`). Without them the catalog and translation routes return 503.
- TMDB and IGDB are free while the app is non-commercial. Any revenue requires a paid plan (TMDB) or a partnership (IGDB).
- TMDB and IGDB require visible attribution in the app: the TMDB logo and notice, and a credit to IGDB.com. TMDB requires it in a "Credits" or "About" section and IGDB in a fixed place, so both stay together under the "Créditos" title in the footer of `LoggedInLayout`, on every screen that requires the login.

Running locally (requires Docker running):

- `./mvnw spring-boot:run` from `backend/`, or the "Spring Boot: backend" launch configuration in VS Code. Spring Boot starts the PostgreSQL container from `backend/compose.yaml` (host port `5433`) and connects to it automatically.
- `./mvnw verify` runs the tests against a Testcontainers PostgreSQL.
