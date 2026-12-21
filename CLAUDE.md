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
- `frontend/src/app/app.config.ts`: `providePrimeNG` with the Aura preset and the pt-BR translation from `primelocale`, which covers PrimeNG's built-in texts (date picker months and days, buttons, filters). PrimeNG styles go in the `primeng` CSS layer, so Tailwind utilities override them.
- `frontend/.postcssrc.json`: Tailwind PostCSS plugin.
- `frontend/.prettierrc`: `prettier-plugin-tailwindcss` sorts Tailwind classes on format.
