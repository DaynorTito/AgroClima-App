# 005 - Registration: Technical Plan

## 1. Components

```text
data/remote/api/UserApi.kt            + POST users (@Headers X-Public)
data/remote/dto/RegisterRequestDto, RegisterResponseDto
data/repository/RegistrationRepository.kt (+Impl)    register(RegistrationData, PickedLocation)
domain/model/RegistrationData.kt                      names, identifier, password, alerts
domain/validation/RegistrationValidators.kt           name, identifier, password, confirm
ui/auth/register/ RegisterFragment, RegistrationViewModel (graph-scoped), RegisterUiState
ui/location/RegisterLocationHandler.kt                REGISTER handler for spec 004
res/navigation: nested graph `registration_graph` (S04 -> S05)
```

## 2. Decisions

| ID | Decision | Reason |
|----|----------|--------|
| D-005-1 | The ViewModel is scoped with `navGraphViewModels(R.id.registration_graph)`. | Shares data between S04 and S05 and discards it when the graph is left. |
| D-005-2 | Validators are pure functions returning an error key or `null`; the ViewModel turns them into `@StringRes`. | Unit tests without Android. |
| D-005-3 | Identifier regex: email via a conservative pattern (`android.util.Patterns` is avoided in pure tests; use an own regex) or exactly `[A-Za-z0-9]{3,30}`; max 255 total. | Mirrors the API rule without depending on the Android framework. |
| D-005-4 | Server-side field errors are stored in the state as `Map<FormField, String>` and cleared when the user edits that field. | Clear error lifecycle. |
| D-005-5 | The handler returns `LocationConfirmResult.Done` on success and the repository result carries the identifier used to prefill Login. Navigation to Login is done by the fragment with a one-time argument. | Keeps 004 unaware of navigation targets. |
| D-005-6 | 409 and 400 results are reported as navigation events (`ShowConflict`, `ShowFieldErrors`) that pop back to S04. | AC-005-08, AC-005-09. |

## 3. Test strategy

Validator unit tests with boundary values (50/51 characters, 3/30 characters, 8/128 characters). ViewModel tests for form state, error mapping and one-shot navigation events. Repository test with MockWebServer for the exact request body (no `confirmPassword`, optional city and country omitted) and for 201, 400, 409. Manual end-to-end against the local backend.

## 4. Risks

| Risk | Mitigation |
|------|------------|
| Backend "symbol" definition differs from the client rule | Server error wins and is shown; record the real rule (`OI-12`) |
| User loses the typed password after process death | Accepted by design; fields are empty and re-entered |
| Duplicate identifier differing only by case | Backend lowercases; the dialog text covers both cases |
