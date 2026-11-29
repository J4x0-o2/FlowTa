# FlowTa debts

## Objective
Track the debts the user owes: create each debt separately, register payments (abonos)
from an account, and get an optional payment reminder chosen at creation time.

## Problem / Why
FlowTa only tracks accounts, movements and goals. Debts (bank loans, credit cards, money
borrowed from family) live outside the app, so the user can't see how much is still owed
or get reminded to pay.

## Design source
Canvas (approved 2026-11-28): https://claude.ai/artifact/AryAEEc6vtroWWFsPMfefW
Artboards (row "Deudas"): ProfileDebts (entry), DebtsList, DebtNew, DebtDetail, DebtPayment.

## Scope (authorized)
- Only debts the user owes (no "money owed to me").
- Entry point: Profile screen, new "Mis Deudas" section below "Mis Cuentas"
  (+ Nueva button, summary card linking to the list). No header icon on the home screen.
- Profile "Categorías" and "Cerrar sesión" sections stay exactly as they are.
- Debt: name, creditor, total amount, optional deadline, optional reminder
  (once / weekly / monthly, day, time). Reminder turns off when the debt is paid off.
- Payment: amount (≤ remaining balance), source account, optional note. It lowers the
  account balance and shows up in the feed as an EXPENSE of category "Deudas"
  (category created on demand if missing).
- Account reset keeps debt payments (account + amount); debt balance unchanged; their link
  to the deleted movement is cleared. Rationale: the money already left the account, so
  undoing payments on reset would let the user pay twice.
- Deleting a debt removes the debt and its payments; the "Deudas" expense movements stay.
- Delete-account cleanup of debt payments is deferred until a delete-account UI exists
  (no UI calls `DeleteAccountUseCase` and FK enforcement is off).
- Paid-off debts move to a collapsed "Saldadas" group.

## Constraints
- Kotlin, Compose M3, Hilt, SQLDelight 2.0.2 with `verifyMigrations` (new `2.sqm`, schema `3.db`).
- Build with `JAVA_HOME` = Android Studio jbr; don't run SQLDelight generate-schema and
  verify-migration in the same gradle invocation.
- Base branch: `feat/ui-v2-06-metrics-fixes` (UI v2 PRs #2→#7 still open).
- Test on emulator AVD `Pixel_6` before calling it done.

## TDD
- Mode: strict, ON. Source: user global config ("Strict TDD Mode: enabled").
- Runner: `./gradlew testDebugUnitTest` (JUnit4 + MockK + Turbine + SQLDelight JVM driver).

## Tasks
- [x] T1 Data: `debt` + `debt_payment` tables, migration `2.sqm`, schema snapshot, domain
  models, `DebtRepository`, create/list/detail/delete use cases; wipe-all cleanup covers
  debts. Account reset keeps debt payments (decision changed 2026-11-28, done in T2).
- [x] T2 Payments: `AddDebtPaymentUseCase` in one DB transaction (payment row, expense
  movement "Deudas", account balance, debt balance, paid-off state); `paid_off_at` is the
  single source of truth for paid-off; account reset keeps payments (link cleared).
- [x] T3 Reminders: next-trigger calculation, WorkManager worker + scheduler,
  notification channel, cancel on paid-off / delete. Validate one-time reminder date
  (not in the past). POST_NOTIFICATIONS runtime request -> T4 (worker skips posting
  without it but still reschedules); notification carries extra `debt_id` for T4 deep link.
- [x] T4 UI: Profile "Mis Deudas" section, navigation, list, new debt, detail, payment sheet.
- [x] T5 Release 1.3.0: version bump, README "Novedades en 1.3.0", emulator smoke test.

## Acceptance criteria
- Several debts coexist, each with its own balance and payment history.
- A payment lowers the debt and account balances and appears as a "Deudas" expense.
- A payment can't exceed the remaining balance; reaching 0 marks the debt paid off.
- Reminder fires at the chosen schedule and stops once the debt is paid off or deleted.
- Existing data survives the migration (`verifyMigrations` green).

## Checks
`./gradlew testDebugUnitTest`, `./gradlew verifySqlDelightMigration`, `./gradlew assembleDebug`,
emulator smoke test on `Pixel_6`.

## Delivery
- Forecast: ~2000 authored lines → over the 400-line budget; one PR per task, stacked.
- Slices (stacked, one PR per branch, base of the first = feat/ui-v2-06-metrics-fixes / PR #7):
  feat/debts-01-data (T1) → feat/debts-02-payments (T2) → feat/debts-03-reminders (T3)
  → feat/debts-04-ui (T4 + polish + fixes) → feat/debts-05-release (T5).
  Pushed 2026-11-29 to github as stacked PRs #8 → #9 → #10 → #11 → #12 (diffs verified clean);
  #8, #9, #10, #11 carry a size:exception note (887 / 469 / 1071 / 3186 lines, one cohesive unit each).

## Progress
| Task | Route | Commit | Checks | Review |
|------|-------|--------|--------|--------|
| T1 | delegated (writer trigger: 2+ non-trivial files) | ca51c6c | testDebugUnitTest 347 green; assembleDebug OK; verifyStagingFlowTaDatabaseMigration OK (up-to-date from completed run); debug/release verify reported OK by writer | high risk → granted → 4-lens approved, acknowledged (lineage review-334f1a1feab8d07c); 10 advisory findings, follow-ups folded into T2/T3 |
| T2 | delegated (writer trigger: 2+ non-trivial files) | 4ee1594 | RED observed (20 failing); testDebugUnitTest 367 green; assembleDebug OK; no schema change | medium, review_due=false (under_budget, 472 lines since ca51c6c) — pending in slice; parent spot check: Debt+AccountReset tests green |
| T3 | delegated (writer trigger: 2+ non-trivial files) | 18d9f0b | RED observed (46 failing of 98 in debts tests); testDebugUnitTest 421 green; assembleDebug OK; no schema change | medium, review_due=false (under_budget, 1535 lines since ca51c6c) — pending in slice; parent spot check: Debt tests green |
| T4 | delegated (writer trigger: 2+ non-trivial files) | 501388a, f727d02, 45918af | RED observed (48 failing of 48 new presentation/use-case tests; NewDebt RED at compile level); testDebugUnitTest 478 green; assembleDebug OK; no schema change; emulator test pending (parent) | medium, review_due=false (under_budget per assess vs ca51c6c) — pending in slice |

## Emulator smoke test (2026-11-29, Pixel_6, debug build of 45918af)
Passed: migration on existing data; Profile "Mis Deudas" empty state; new debt form (monthly day 10,
deadline picker, live "Te aviso…" line); POST_NOTIFICATIONS prompt (denied → still saved);
Profile summary; list (hero, Próximo pago, card, reminder label); detail; payment sheet
(Nequi $300,000 → 7%, account balance updated; "Último abono"/"Pagar todo" chips; payoff →
"Saldada", 100%); "Deudas" expenses in home feed, balance −$4,000,000; "Deudas" type created;
Profile "No debes nada por ahora · Ver deudas saldadas"; Categorías unchanged.
Not exercised on device: notification firing/tap, reminder edit sheet, delete, dark theme.
Polish found:
- P1 "a. m.." double period in the "Te aviso…" line. FIXED a7770c9
- P2 Payment rows render as separate cards; design shows them inside the "Abonos" card. FIXED a7770c9
- P3 Paid-off debt still shows its reminder label ("Mensual · día 10"); should read as off. FIXED a7770c9 ("Apagado · deuda saldada"; deadline drops its countdown)

Polish (a7770c9, inline, TDD): RED = DebtsTextTest compile errors (isPaidOff, deadlineDetailLabel, confirmationTail); GREEN = 481 tests, 0 failures; assembleDebug OK; re-verified P1–P3 on Pixel_6.

## Emulator round 2 (2026-11-29, build a7770c9)
Passed: notification (forced WorkManager job) shows "Recordatorio de pago · Tarjeta Nu · te quedan $1,500,000 COP"
on channel debt_reminders; tapping it opens that debt's detail (app in background); job rescheduled to the next
occurrence; reminder edit Mensual→Semanal viernes replaces the job (+5d8h); reminder off removes the job;
paying off cancelled the job; delete removes the job and keeps the "Deudas" expenses (balance unchanged);
dark theme on Profile, form, list, detail and payment sheet.
Cold start verified in round 3: process killed with `am kill`, notification tap opens the detail.
Found:
- F1 Deleting a debt opened from the notification returns to Home (its back stack) and the "Deuda eliminada"
  snackbar is not shown there. FIXED 76ec990: reminder tap stacks Home → Debts → Detail (`debtReminderRoutes`);
  root cause of the missing snackbars (also "Deuda creada"): `ConsumeNavMessage` cleared the key inside a
  LaunchedEffect keyed on it, cancelling its own showSnackbar; plus the detail popped on "debt vanished"
  before the Deleted effect (now `isDeleting` + single `leave()`).
- F2 Dark theme: "Ver deudas y abonar" (Indigo500 on dark card) has low contrast. FIXED 76ec990 (colorScheme.primary).
- Pre-existing, app-wide (not debts): status bar icons stay dark in dark theme. FIXED 670434f at user request
  (SystemBarStyle.auto driven by the app theme, not the device).

Round 3 (76ec990): RED = NotificationRoutesTest, DebtDetailViewModelTest.isDeleting, DebtsNavMessageTest (compile);
GREEN = 484 tests, 0 failures; assembleDebug OK; re-verified F1–F3 + snackbars on Pixel_6 (dark and light).

## T5 (2026-11-29)
versionCode 4 / versionName 1.3.0; README "Novedades en 1.3.0", features, architecture and schema v3 updated.
Checks: testDebugUnitTest 484/0; assembleDebug + assembleRelease OK; release APK badging 1.3.0 (4), signer
SHA-1 71:54:82:13…:6D:4A (MiCuadre key); 1.3.0 debug installed over existing data on Pixel_6, launches, no crash.
Release APK copied to Desktop/FlowTa-1.3.0.apk (not published as a GitHub release).

## Next step
Merge the UI v2 chain (#2 → #7) first, then #8 → #12 in order, retargeting each next PR to main after a merge.
Then publish GitHub release v1.3.0 with Desktop/FlowTa-1.3.0.apk.
