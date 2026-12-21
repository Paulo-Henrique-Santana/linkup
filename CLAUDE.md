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

## Commits

Follow [Conventional Commits](https://www.conventionalcommits.org/): `<type>(<scope>): <description>`, in English and in the imperative mood (`add`, not `added`).

## Branches

GitHub Flow:

- `main` is always deployable. Do not commit directly to `main`.
- Create short-lived branches from `main` (`feature/<name>`, `fix/<name>`, `chore/<name>`) and merge them back through a pull request.

## Structure

- `frontend/`: Angular app.
