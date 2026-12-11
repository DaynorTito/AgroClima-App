# 005 - Registration: Tasks

Read the constitution, `spec.md`, and `plan.md` before implementation. Commit format: `T-005-nn: summary`.

## Tasks

- [x] **T-005-01 [MOBILE] Registration state and validators**. Add the graph-scoped registration ViewModel, form state, field validation, and password-safe in-memory handling. Depends on: T-003-08, T-002-03. Done when: AC-005-01 to AC-005-04, AC-005-11 and AC-005-12 hold.
- [x] **T-005-02 [MOBILE] Registration API and repository**. Add the public `POST users` request/response DTOs and repository error mapping. Depends on: T-003-02. Done when: AC-005-06 and server error mapping for AC-005-08 to AC-005-10 hold.
- [x] **T-005-03 [MOBILE] Registration form and navigation graph**. Implement S04, password visibility, confirmation, alerts default, helper text, and navigation to S05 without a network request. Depends on: T-005-01, T-003-08. Done when: AC-005-01 to AC-005-05 and AC-005-12 hold.
- [x] **T-005-04 [MOBILE] REGISTER location handler**. Connect registration form state to the REGISTER mode of S05 and preserve the selection on recoverable errors. Depends on: T-005-01, T-004-07. Done when: AC-005-05 and AC-005-10 hold.
- [x] **T-005-05 [MOBILE] Submit registration and map server errors**. Send the exact contract fields, omit unknown city/country and confirmation password, and return field/conflict errors to S04. Depends on: T-005-02, T-005-04. Done when: AC-005-06, AC-005-08, AC-005-09 and AC-005-10 hold.
- [x] **T-005-06 [MOBILE] Route successful registration to Login**. Clear registration state and pass the identifier plus one-time success message to Login without storing a token. Depends on: T-005-05, T-003-08. Done when: AC-005-07 holds.
- [x] **T-005-07 [MOBILE] Validate authentication and registration journeys**. Run the required unit, repository, navigation, and device checks after the login, location-picker and registration implementations are complete. Depends on: T-003-09, T-004-09, T-005-06. Done when: all AC-003, AC-004 and AC-005 criteria have test or manual evidence.
- [x] **T-005-08 [MOBILE] Close out registration**. Update spec status and README only after the acceptance criteria are verified. Depends on: T-005-07. Done when: every acceptance criterion has evidence and the spec status is `Implemented`.

Automated test execution is intentionally scheduled after the complete feature flows, per the owner's request. Do not mark code tasks done or commit them as complete before their required validation passes.

## Acceptance evidence

`T-005-01` evidence: `RegistrationValidatorsTest` passes name, identifier, password and confirmation boundaries. `RegistrationViewModelTest` passes valid-form enablement, field blur clearing, OpenLocation event and password/confirmation clearing after successful confirm.

`T-005-02` evidence: `RegistrationRepositoryImplTest` passes exact 201 request-body fields, city/country omission, no confirmation password, and 400 VALIDATION/409 ALREADY_EXISTS/503 SERVER mapping.

`T-005-03` evidence: `RegisterFragmentTest` passes on Infinix X678B - 14 for default alerts, hidden recovery helper, disabled/enabled Continue, and navigation to S05 before registration submission.

`T-005-04` evidence: `RegistrationViewModelTest` passes conflict and validation failure tests, confirming form/password retention, identifier conflict marking and password/username field mapping.

`T-005-05` evidence: `RegistrationRepositoryImplTest` verifies exact request fields and 400/409/503 mapping. `RegistrationViewModelTest` verifies duplicate confirmations are prevented and recoverable failures keep form state.

`T-005-06` evidence: Successful confirm in `RegistrationViewModelTest` clears names, identifier, password and confirmation and retains the completed identifier. `LocationPickerFragment` passes identifier/account-created arguments to Login, and `LoginFragmentTest` verifies prefill and one-time snackbar without token storage.

`T-005-07` evidence: Combined JVM and connected validation passes; 21 instrumented tests pass on Infinix X678B - 14. `RegisterFragmentTest.backFromLocationKeepsFormAndLeavingGraphDiscardsIt` verifies AC-005-13.

`T-005-08` evidence: Spec 005 and README status are updated to Implemented after every AC-005 criterion has unit, repository, device or code-review evidence.

| AC | Evidence |
|----|----------|
| AC-005-01 | `RegistrationValidatorsTest`, `RegistrationViewModelTest`, `RegisterFragmentTest` |
| AC-005-02 | `RegistrationValidatorsTest.identifierAcceptsEmailOrAlphanumericUsername` |
| AC-005-03 | `RegistrationValidatorsTest.passwordRequiresLengthAndAllCharacterCategories` |
| AC-005-04 | Default checked state in `RegisterFragmentTest`; ViewModel `alerts` state is true by default |
| AC-005-05 | `RegisterFragmentTest.registrationFormDefaultsAndNavigation` opens S05 |
| AC-005-06 | `RegistrationRepositoryImplTest.registerSendsOnlyContractFieldsAndOmitsUnknownPlaceDetails` |
| AC-005-07 | `RegistrationViewModelTest.successfulConfirmClearsPasswordsAndKeepsCompletedIdentifier`; `LoginFragmentTest` prefill/snackbar |
| AC-005-08 | `RegistrationViewModelTest.conflictFailureMarksIdentifierAndKeepsForm`; repository conflict mapping |
| AC-005-09 | `RegistrationViewModelTest.validationFailureMapsPasswordAndIdentifierFields` |
| AC-005-10 | `RegistrationViewModelTest`, `LocationPickerViewModelTest` and repository 503 mapping |
| AC-005-11 | Password/confirmation fields are ViewModel memory state, `saveEnabled=false`, and success test clears them |
| AC-005-12 | `RegisterFragmentTest` verifies recovery helper hidden when feature flag is false |
| AC-005-13 | `RegisterFragmentTest.backFromLocationKeepsFormAndLeavingGraphDiscardsIt` passes on device |
