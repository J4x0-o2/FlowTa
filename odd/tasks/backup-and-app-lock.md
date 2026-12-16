# Backup export/import + optional app lock + About (1.7.0)

Objective: users export and restore their data from a file saved wherever they choose, can lock the app with the phone's biometrics/PIN, and see author and repository in Settings.
Branch: `feat/backup-and-app-lock` (from main at 1.6.1). Delivery: ask-on-risk. Test runner: `sh gradlew testDebugUnitTest` (+ emulator Eve_Pixel7_API36 for UI checks).

## Specs

- **S1 — Optional app lock.** User: "lo del tema del bloqueo, ¿sabien? Que sea opcional, podemos reemplazar por eso". Off by default, switch "Bloqueo de la app" in Settings. Uses the device's biometrics or screen lock. Asks when the app opens and when it comes back after 1 minute in the background. "Cerrar sesión" is removed from Profile.
- **S2 — Export.** User: "ellos se alizan donde la quieran guardar. Si en el teléfono, si en el drive, si en la nueva que quieran"; "sin depender de Google". Storage Access Framework. Contains the whole database plus theme, currency and the goals option; never the lock setting.
- **S3 — Restore.** Validates the file, shows its date and contents, asks for confirmation, then REPLACES current data (no merge) in one transaction: on failure current data stays intact. Reschedules debt reminders.
- **S7 — Nothing is lost if a copy or a restore fails.** User: "no se borren los datos actuales hasta que se confirme el 100% de que la copia fue 100% efectiva su restauración. Y que al momento de restaurar se haga rápidamente una copia de lo que es actual en caso de que falle la restauración". Restore stores a verified copy of current data first, compares the restored rows with the backup before committing, and an interrupted one is settled on the next launch; "Deshacer la última restauración" brings the replaced data back. Export never writes over an existing file and reads back what it wrote.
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
- T6 — S7 safe export and restore (R4-001, R4-002, R4-004): inline, done (BackupRestoreTest 15, DocumentBackupFilesTest 6, BackupViewModelTest 11; emulator).
- T5 — emulator checks, README, version 1.7.0: inline, done. Publishing (push, PR, GitHub release, APK to Drive) is the user's decision.

## Log

- L1 (2026-12-12, user, verbatim): "Ok, ya entiendo, mira, yo estoy pensando en algo, o sea, lo del tema del bloqueo, ¿sabien? Que sea opcional, podemos reemplazar por eso, pero me gustaría buscar una forma de poder tener un respaldo, que los usuarios se vean respaldos sus datos sin depender de Google, porque pues ahora Google me pide una cuenta de Google console para que eso pueda funcionar el tema de guardarlo en drywall y toda la cuestión, pero si es alguna otra forma de ¿Puedes hacer allí o no es tan complicado hacerlo con Google Confesor?"
- L2 (2026-12-12, user, verbatim): "Sí, me gustó esa idea. Porque, o sea, yo lo que quiero es que las problemas puedan exportar sus datos en caso de que quieran hacer una copia de seguridad y que ellos se alizan donde la quieran guardar. Si en el teléfono, si en el drive, si en la nueva que quieran. Sí, esa es la idea.Eso es una implementación, guárdalas para iniciarlas en la próxima sesión, listo?"
- L3 (2026-12-12): Plan saved; no code written. Next step: confirm S3-S5 open decisions, then explore the settings/profile screens and the DB layer before T1/T2.
- L4 (2026-12-16, user, verbatim): "Claude vamos a hacer los cambios pendientes en flowta y añadiremos el aviso del autor junto al link de github en los ajustes como está en Eve. Ademas agregaremos a funciones de los backups"
- L5 (2026-12-16): Design for 1.7.0 proposed (S1-S6 as above, JSON format, automatic backup left out). User, verbatim: "Me parece perfecto".
- L6 (2026-12-16): Emulator (API 36, minified staging build): encrypted export, "Borrar todos los datos", wrong password, right password and restore brought the account and balance back; lock asked on cold start and after 65 s, not after 5 s; a re-lock behind an open picker still saved the file. Not tested: real phone, fingerprint, Drive as target, Android 10 (API 29) prompt path.
- L7 (2026-12-16): Independent verifier: no lock bypass, 606 tests green. Native review of 8edfe0b approved (risk, resilience, reliability) with non-blocking follow-ups: a failed export over an existing copy can destroy it and leave a truncated file (R4-001); process death between the restore commit and the last steps skips preferences and reminders (R4-002); a ~40 MB file picked by mistake may exhaust memory on small heaps (R4-003); export and restore failures are not logged (R4-004); the recents preview is only hidden on Android 13+ (R1). Reference checks between rows were rejected on purpose: the app lets users delete categories in use, so real backups can hold orphan rows.
- L8 (2026-12-16, user, verbatim): "Corrigimos los dos primeros, es importante tener en cuenta este tipo de cosas de que no se borren los datos actuales hasta que se confirme el 100% de que la copia fue 100% efectiva su restauración. Y que al momento de restaurar se haga rápidamente una copia de lo que es actual en caso de que falle la restauración."
- L9 (2026-12-16): 621 tests green; removing the row comparison makes its test fail, as expected. Emulator (debug build): export over an existing file refused and the file untouched; restore, app restart and undo went 340,000 -> 250,000 -> 340,000; a simulated interruption after the commit applied the pending preferences on launch; "Borrar todos los datos" also deletes the undo copy.
- L10 (2026-12-16): Independent verifier broke S7 in two places, both fixed with tests that failed first: an income recorded by MiCuadre between the copy and the replacement was lost (the replacement now checks, inside its transaction, that current data is still the copied one, and retries); an income recorded at startup before an interrupted restore was settled deleted the undo copy (it is now kept whenever the outcome is unknown). Accepted: a provider that serves stale empty reads makes a complete export be reported as failed and deleted; a crash in the middle of "Borrar todos los datos" can leave the undo copy. 625 tests green; restore and undo repeated on the emulator.
- L11 (2026-12-16): Native review of 8edfe0b..3251dad approved. Non-blocking follow-ups: the check that a new document is empty has no retry, so a provider that cannot serve it yet makes the export fail without writing (check with Drive on a real phone); `FileRestoreJournal.clear()` ignores a failed deletion; tests read `hasPrevious` from a new instance instead of the same one.
- L12 (2026-12-16, user, verbatim): "Perfecto, comprobado se guardó en drive sin problemas. Hagamos este test: - Falta un test que compruebe que la opción de deshacer aparece y desaparece sin reiniciar la app. antes de subir a mian". Export to Drive confirmed on the user's phone. Test added on a single journal instance (restore shows the option, erasing all data hides it); it fails when either update is removed. 626 tests green.
- L13 (2026-12-16, user, verbatim): "El bloqueo con huella y pin funciona. DIme que es lo que sucede con android 10? SOluciones esos pendientes"
- L14 (2026-12-16): 1.7.1. GoalsFlowTest was failing because of a real defect, not the test: the confirm button of the contribute sheet was unreachable with the keyboard open. Fixed there and in the debt payment, new account and categories sheets. Empty-document check retries; a failed deletion of the undo copy is reported; FLAG_SECURE hides recents on Android 10-12 while the lock is on (also blocks screenshots). 629 unit tests green; instrumented 2/2 on API 36 and API 29. Android 10 emulator (API 29): lock with PIN on enable, cold start and after 65 s, blank recents, encrypted export, restore, undo and debt payment. Not tested on Android 10: fingerprint. An encrypted export took about 13 s there (debug build, key derivation).
