# AgroClima - Spec-Driven Development Artifacts

Android client for AgroClima (crops, plants, weather forecast, alerts and care information for farmers). This repository holds the SDD artifacts that an implementation agent (GitHub Copilot in VS Code) uses to build and verify the app.

## Folder map

```text
agroclima/
├── .github/copilot-instructions.md        repository-wide agent instructions
├── .specify/memory/constitution.md        rules for everything (read first)
├── specs/
│   └── NNN-name/
│       ├── spec.md
│       ├── plan.md                       (when created)
│       ├── tasks.md                      (when created)
│       └── open-questions.md             (when needed)
├── docs/
│   ├── api/       backend-change-register.md
│   ├── ui/        ui-spec-change-log.md
│   ├── course/    technic-guide.md
│   └── architecture/ decision-log.md, traceability-matrix.md, baseline-audit.md (T-001-01), delivery-report.md (T-018-13)
└── README.md
```

The API guide, UI Spec and original course document should be added as read-only references under `docs/api/`, `docs/ui/` and `docs/course/` when available. Record deviations in the corresponding change or decision documents.

## How to work

1. Read the constitution.
2. Pick the next unchecked task of the lowest-numbered spec whose dependencies are done (`docs/architecture/decision-log.md`, section 4).
3. Read that spec's `spec.md`, `plan.md`, `tasks.md` and its references.
4. Implement one task, run its checks, tick it with evidence, commit `T-<spec>-<nn>: summary`.
5. If something is ambiguous, write it in `specs/<id>/open-questions.md` and ask; do not guess.

## Spec status

| Spec | Name | Priority | Status |
|------|------|----------|--------|
| 001 | app-foundation | P0 | Implemented |
| 002 | design-system | P0 | Implemented |
| 003 | login-session | P0 | Implemented |
| 004 | location-picker | P0 | Implemented |
| 005 | registration | P0 | Implemented |
| 006 | media-photos | P1 | Draft |
| 007 | crop-management | P0 | Draft |
| 008 | crop-details | P0 | Draft |
| 009 | species-catalog | P1 | Draft |
| 010 | plant-management | P0 | Draft |
| 011 | weather-forecast | P0 | Draft |
| 012 | alerts | P1 | Draft |
| 013 | home-dashboard | P1 | Draft |
| 014 | app-settings | P0/P1 | Draft |
| 015 | user-profile | P1 | Draft |
| 016 | push-notifications | P2 | Blocked (Firebase pending) |
| 017 | password-recovery | P2 | Blocked (email provider pending) |
| 018 | release-validation | P0 | Draft |

Statuses: Planned, Draft, Approved, Implemented, Verified, Blocked.

## Identifiers

`FR-NNN-xx` functional requirement, `NFR-NNN-xx` non-functional, `AC-NNN-xx` acceptance criterion, `T-NNN-xx` task, `D-xx` decision, `OI-xx` open item, `BD-xx` backend change, `UC-xx` UI change, `C-AAA-xx` constitution rule.
