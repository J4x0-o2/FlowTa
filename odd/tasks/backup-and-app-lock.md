# Backup export/import + optional app lock + About (1.7.0)

Objective: users export and restore their data from a file saved wherever they choose, can lock the app with the phone's biometrics/PIN, and see author and repository in Settings.
Branch: `feat/backup-and-app-lock` (from main at 1.6.1). Delivery: ask-on-risk. Test runner: `sh gradlew testDebugUnitTest` (+ emulator Eve_Pixel7_API36 for UI checks).

## Specs

- **S1 — Optional app lock.** User: "lo del tema del bloqueo, ¿sabien? Que sea opcional, podemos reemplazar por eso". Off by default, switch "Bloqueo de la app" in Settings. Uses the device's biometrics or screen lock. Asks when the app opens and when it comes back after 1 minute in the background. "Cerrar sesión" is removed from Profile.
- **S2 — Export.** User: "ellos se alizan donde la quieran guardar. Si en el teléfono, si en el drive, si en la nueva que quieran"; "sin depender de Google". Storage Access Framework. Contains the whole database plus theme, currency and the goals option; never the lock setting.
- **S3 — Restore.** Validates the file, shows its date and contents, asks for confirmation, then REPLACES current data (no merge) in one transaction: on failure current data stays intact. Reschedules debt reminders.
- **S4 — Optional password.** With a password the file is encrypted; the app warns that a forgotten password makes the copy unrecoverable.
- **S5 — Automatic periodic backup: out of scope for 1.7.0.** Unverified whether Drive allows background writes to a chosen folder.
- **S6 — About.** User: "añadiremos el aviso del autor junto al link de github en los ajustes como está en Eve". "Versión" row; tapping it reveals "Hecho por J4x" and the link `github.com/J4x0-o2/FlowTa`.

## Design

- Format: versioned JSON (`flowta-backup`, version 1) instead of a raw SQLite copy. The raw copy is less code but requires closing and swapping the database under a running app; JSON is validated before touching data and restored in one transaction. Approved by the user.
- Encryption: PBKDF2-HMAC-SHA256 (600,000 iterations) + AES-256-GCM. No third-party crypto.
- File pickers are registered at the activity root, outside the locked content, so a re-lock while the picker is open does not lose the result.
- Lock uses the platform `BiometricPrompt`; no new dependency.
- Android Auto Backup stays enabled as a safety net.

## Tasks

- T1 — S2, S3, S4 backup engine (codec, encryption, repository, restore use case): inline, done (BackupRestoreTest, 8 tests; tables unchanged, DatabaseSchemaTest and MigrationSnapshotTest green; `verifySqlDelightMigration` hangs on this machine, as already noted in history-weekly-monthly.md, so it was not confirmed).
- T2 — S2, S3, S4 backup UI (pickers, dialogs, Settings rows): inline, done (BackupViewModelTest, 9 tests; emulator).
- T3 — S1 app lock, removal of "Cerrar sesión": inline, done (AppLockViewModelTest, 7 tests; emulator with PIN).
- T4 — S6 About: inline, done (emulator).
- T5 — emulator checks, README, version 1.7.0: inline, done. Publishing (push, PR, GitHub release, APK to Drive) is the user's decision.

## Log

- L1 (2026-12-12, user, verbatim): "Ok, ya entiendo, mira, yo estoy pensando en algo, o sea, lo del tema del bloqueo, ¿sabien? Que sea opcional, podemos reemplazar por eso, pero me gustaría buscar una forma de poder tener un respaldo, que los usuarios se vean respaldos sus datos sin depender de Google, porque pues ahora Google me pide una cuenta de Google console para que eso pueda funcionar el tema de guardarlo en drywall y toda la cuestión, pero si es alguna otra forma de ¿Puedes hacer allí o no es tan complicado hacerlo con Google Confesor?"
- L2 (2026-12-12, user, verbatim): "Sí, me gustó esa idea. Porque, o sea, yo lo que quiero es que las problemas puedan exportar sus datos en caso de que quieran hacer una copia de seguridad y que ellos se alizan donde la quieran guardar. Si en el teléfono, si en el drive, si en la nueva que quieran. Sí, esa es la idea.Eso es una implementación, guárdalas para iniciarlas en la próxima sesión, listo?"
- L3 (2026-12-12): Plan saved; no code written. Next step: confirm S3-S5 open decisions, then explore the settings/profile screens and the DB layer before T1/T2.
- L4 (2026-12-16, user, verbatim): "Claude vamos a hacer los cambios pendientes en flowta y añadiremos el aviso del autor junto al link de github en los ajustes como está en Eve. Ademas agregaremos a funciones de los backups"
- L5 (2026-12-16): Design for 1.7.0 proposed (S1-S6 as above, JSON format, automatic backup left out). User, verbatim: "Me parece perfecto".
- L6 (2026-12-16): Emulator (API 36, minified staging build): encrypted export, "Borrar todos los datos", wrong password, right password and restore brought the account and balance back; lock asked on cold start and after 65 s, not after 5 s; a re-lock behind an open picker still saved the file. Not tested: real phone, fingerprint, Drive as target, Android 10 (API 29) prompt path.
- L7 (2026-12-16): Independent verifier: no lock bypass, 606 tests green. Native review of 8edfe0b approved (risk, resilience, reliability) with non-blocking follow-ups: a failed export over an existing copy can destroy it and leave a truncated file (R4-001); process death between the restore commit and the last steps skips preferences and reminders (R4-002); a ~40 MB file picked by mistake may exhaust memory on small heaps (R4-003); export and restore failures are not logged (R4-004); the recents preview is only hidden on Android 13+ (R1). Reference checks between rows were rejected on purpose: the app lets users delete categories in use, so real backups can hold orphan rows.
