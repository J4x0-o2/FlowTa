# Goals (Metas de ahorro) + instrumented tests

Objective: ship savings goals as their own "piggy banks" plus a first instrumented (androidTest) suite. Branch chain
`feat/goals-*` on top of `fix/ui-insets-connected-apps` (fa403bd). Delivery: ask-on-risk. Runners: `./gradlew testDebugUnitTest`
(unit) and `./gradlew connectedDebugAndroidTest` (instrumented, AVD Pixel_6). Designs: canvas row "Metas" in
https://claude.ai/artifact/AryAEEc6vtroWWFsPMfefW (ProfileGoals, GoalsList, GoalNew, GoalDetail, GoalMove, GoalFeed, GoalSettings).

## Specs

- S1 Goal model. User: "si tengo una meta esta seria como una cuenta de ahorros a la cual puedo guardarle dinero
  independientemente de la fuente de ese capital, sea por Nequi, efetivo, etc." A goal has name, target amount and an
  optional deadline; it is separate from accounts. Legacy `mode`/`periodicity` columns are stored as SAVINGS/MONTHLY
  and not shown (assumption, approved with the plan).
- S2 Contributions. Approved model: "Aportar saca dinero de cualquier cuenta (Nequi, Efectivo, etc.) y lo pasa a la
  meta. Queda registrado en el historial como una transferencia de esa cuenta hacia la meta". The account balance goes
  down by the amount, the goal goes up, atomically. Not allowed above the account balance (same rule as transfers).
- S3 Withdrawals (approved with the plan): "Retirar es lo inverso: devuelve el dinero a la cuenta que usted elija".
  Not allowed above what the goal holds. Deleting a goal that holds money asks which account gets it back; the goal
  and its movements are then removed.
- S4 Savings accounts untouched. User: "la cuenta de ahorros sigue siendo ahorro general" / "Las cuentas de ahorros
  siguen igual ... sin mezclarse con las metas" (confirmed "Exactamente como describiste").
- S5 Capital Total toggle. User: "adjuntemos en ajustes que los valores de ahorros se puedan o no mostrar en el capital
  total, pero que al ver las metas se pueda observar los montos" — scope: "Solo metas". Settings switch "Incluir metas
  en el Capital Total", ON by default. ON: Profile Capital Total and the home balance = accounts + goals. OFF: accounts
  only. Goals screens always show amounts.
- S6 Screens per the canvas: Profile section "Mis Metas" (+ Nueva, summary card, "Ver metas y aportar"); goals list
  with total saved and per-goal progress; new goal form (name, target, optional deadline, monthly suggestion when a
  deadline exists); goal detail (saved, remaining, ring, deadline, "Para llegar a tiempo $X / mes", movements, Retirar /
  Aportar, menu Editar / Eliminar); Aportar/Retirar sheet (tabs, amount, account, note, preview).
- S7 Home feed: contributions and withdrawals show as centered teal bubbles "Cuenta → Meta: Nombre" /
  "Meta: Nombre → Cuenta".
- S8 Instrumented tests. User: "continuar con la integración de las metas junto a las pruebas instrumentadas". Set up
  androidTest (Compose UI test, Hilt testing, custom runner) with an in-memory database so the emulator's real data is
  never touched; end-to-end tests for create goal, contribute, withdraw, the Settings toggle, and registering a movement.
- S9 Release 1.4.0 with README "Novedades en 1.4.0"; every task checked on the Pixel_6 emulator.

## Tasks

| ID | Specs | Route | Status | Evidence |
|----|-------|-------|--------|----------|
| T1 | S1-S3 | inline | done | f30daaa; RED 14/14 NotImplementedError → GREEN 14/14 (GoalRepositoryTest) |
| T2 | S5 | inline | done | 4a8854f; RED compile → GREEN GetTotalCapitalUseCaseTest 4 + SettingsViewModelGoalsTest 2; Profile capital wiring in T3 |
| T3 | S6 | delegated (context backstop; parallel with T4, disjoint surfaces) | done | 5b31e1b; writer RED 207 compile errors → GREEN 70 new tests; parent spot check full suite 578/0; emulator: create, contribute, withdraw, delete with refund (Nequi restored to 4,160,000), list, profile, settings OK; 170cbe1 adds the route label to lone goal bubbles |
| T4 | S7 | inline | done | 097775f; RED compile → GREEN FeedGoalTest 4, FeedGroupingTest 17 |
| T5 | S8 | delegated (writer trigger a: parallel with T1-T2, disjoint surface: build files + androidTest) | done | 1919db3 + 7a4954e; connectedDebugAndroidTest 2/2 on Pixel_6 (API 37); emulator data backed up and restored byte-identical |
| T6 | S9 | inline | done | version 1.4.0 (versionCode 6), README + CLAUDE.md; 0c9794a extra: NewDebt save button insets |

## Log

- L1 (2026-11-30, user, verbatim): "Ah no, vamos con los siguiente, vamos a continuar con la integración de las metas
  junto a las pruebas instrumentadas para esta session"
- L2 (2026-11-30, user): chose "Transferencia a ahorros" semantics, clarified: "Me suena la segunda opcion que me
  sugeriste, ya que si tengo una meta esta seria como una cuenta de ahorros a la cual puedo guardarle dinero
  independientemente de la fuente de ese capital, sea por Nequi, efetivo, etc. Pero que esto afecte si tengo una cuenta
  de ahorros, ya que esta es de ahorros general en cambios las metas son de ahorro con un objetivo" → confirmed "NO
  afecte": "Exactamente como describiste."
- L3 (2026-11-30, user): "Ahora adjuntemos en ajustes que los valores de ahorros se puedan o no mostrar en el capital
  total, pero que al ver las metas se pueda observar los montos, entiendes?" → "Solo metas".
- L4 (2026-11-30, user): designs + plan approved: "Todo me parece perfecto". Fix 1.3.1 committed as fa403bd on
  `fix/ui-insets-connected-apps`.
- L5 (2026-11-30): T5 writer note — `connectedDebugAndroidTest` UNINSTALLS the app and wipes the emulator's real FlowTa
  data. Back up first with `adb exec-out run-as com.j4x.flowta cat databases/flowta.db > file` (never `adb shell cat`,
  it turns LF into CRLF and corrupts the binary), restore with push + `run-as cp`. Backup:
  Documents/FlowTa-backups/2026-11-30-pre-androidtest/. Test DB is in-memory (`TestDatabaseModule`); DataStore isolated by
  `HiltTestRunner` (filesDir redirected). Espresso 3.7.0 needed on API 37. Engram mirror pending (Engram resolves the
  home folder, not this repo).
- L6 (2026-11-30): all tasks done. Branch chain feat/goals-01-data → 02-capital → 03-androidtest → 04-feed → 05-screens → 06-release (one linear history on top of fix/ui-insets-connected-apps). Push/PR pending user decision.
- L7 (2026-11-30): independent verifier (whole feature, base main): S1-S5, S7 pass; S6/S8/S9 not verifiable read-only
  (covered by emulator checks and connected run). Reported B1 "resetting an account that received a goal withdrawal
  raises the goal" — judged NOT a defect: account reset erases that account's history (balance → new starting
  balance), so undoing its goal movements both ways is the symmetric, money-conserving behavior, already pinned by
  `GoalRepositoryTest.accountReset_undoesThatAccountsMovementsOnGoal`. Advisories kept as follow-ups: contributions
  can exceed the target (allowed), double compare without epsilon (same as transfers).
