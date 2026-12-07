# Contributing

## Workflow

1. Every change starts from an issue, created with one of the [issue templates](.github/ISSUE_TEMPLATE).
2. Create a branch from `main` named after the issue:
   - `feature/<issue>-<short-description>`, for example `feature/12-focus-sessions`
   - `fix/<issue>-<short-description>`, for example `fix/31-schedule-timezone`
3. Open a pull request using the template and link the issue with `Closes #<issue>`.
4. `main` is protected: changes only land through a pull request with CI passing.

## Commit messages

Commits follow [Conventional Commits](https://www.conventionalcommits.org):

```
<type>(<optional scope>): <summary in the imperative mood>
```

| Type | Use it for |
| --- | --- |
| `feat` | A new feature |
| `fix` | A bug fix |
| `test` | Adding or fixing tests |
| `docs` | Documentation only |
| `refactor` | Code changes that neither fix a bug nor add a feature |
| `build` | Build system or dependencies |
| `ci` | CI configuration |
| `chore` | Anything else that does not touch production code |

Examples: `feat(backend): add focus session endpoint`, `test(nextdns): cover rate limit responses`.
