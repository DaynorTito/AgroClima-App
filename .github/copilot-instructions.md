# Instructions for GitHub Copilot (AgroClima)

This repository is developed with Spec-Driven Development. Do not improvise features.

Before any task, read in this order:
1. `.specify/memory/constitution.md`
2. `specs/<id>/spec.md`, `plan.md`, `tasks.md` of the spec that owns the task
3. The documents listed under "References" in that spec
4. `docs/architecture/decision-log.md`, `docs/api/backend-change-register.md`, `docs/ui/ui-spec-change-log.md`

Hard rules (details in the constitution):
- Kotlin, XML layouts with ViewBinding, Fragments, Navigation Component with Safe Args, MVVM with `StateFlow`. No Compose, no LiveData, no Hilt.
- Retrofit + OkHttp + kotlinx.serialization; Room; DataStore; WorkManager only for retryable background work.
- Everything in English: code, comments, commits and every user-visible string (as string resources).
- No hardcoded colors, dimensions or strings. Use the theme from spec 002.
- Never log or commit passwords, tokens, keys or credentials. No `allowBackup`. No `fallbackToDestructiveMigration`.
- Branch on HTTP status and `error.code`, never on message text. PATCH bodies must distinguish omitted from `null`.
- Do not implement against `NEW` or `MODIFY` contracts without reading their `BD-xx` entry. Do not touch out-of-scope features.
- One task at a time, in dependency order. One commit per task: `T-<spec>-<nn>: summary`.
- If a spec is ambiguous or contradicts another document, stop and write the question in `specs/<id>/open-questions.md`.
- Do not edit the original reference documents; record differences in the change registers.
