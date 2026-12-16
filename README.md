# FlowTa

**Tus ingresos y gastos, claros.** FlowTa es una app Android de finanzas personales con una interfaz de chat: cada movimiento es una burbuja, los ingresos a la derecha en verde y los gastos a la izquierda en rojo. Registrar algo toma unos toques y todos los datos se quedan en el teléfono.

![FlowTa: pantalla principal en tema claro y oscuro](docs/images/cover.png)

## Cómo instalar

FlowTa se distribuye desde las [releases de GitHub](https://github.com/J4x0-o2/FlowTa/releases/latest)
(versión actual **1.7.1**). Requiere Android 10 o superior. Descarga `FlowTa-<versión>.apk`, ábrelo y
permite la instalación desde esa fuente cuando Android lo pida; también puedes agregar la URL del
repositorio en [Obtainium](https://github.com/ImranR98/Obtainium) para recibir avisos de versiones nuevas.

Desde la 1.1.0 la app se firma con el mismo certificado que MiCuadre (necesario para la integración).
Si tienes instalada una versión firmada con otro certificado, Android no deja actualizarla encima.

## Novedades en 1.7.1

- **Botones siempre a la vista.** Al aportar a una meta o abonar a una deuda, el botón para guardar ya no queda tapado por el teclado ni fuera de la pantalla cuando tienes muchas cuentas. Las hojas de nueva cuenta y de categorías ahora se pueden deslizar.
- **Bloqueo en Android 10 a 12.** Con el bloqueo activo, la vista de apps recientes ya no muestra tus datos. En esas versiones de Android eso también impide tomar capturas de pantalla de FlowTa mientras el bloqueo esté activo.
- **Copias en la nube.** Si el servicio tarda en responder, FlowTa reintenta antes de dar por fallida la copia.
- **Borrar todos los datos** avisa si no pudo eliminar la copia que guardó la última restauración.

Actualiza encima de la 1.7.0 sin perder datos: no hay cambio de esquema.

## Novedades en 1.7.0

- **Copias de seguridad.** Desde *Ajustes › Exportar copia de seguridad* guardas todos tus datos en un archivo, donde tú elijas: el teléfono, Drive o cualquier otra nube instalada. Si quieres, la proteges con una contraseña y el archivo queda cifrado; si la olvidas, esa copia no se puede recuperar. Al guardar, FlowTa relee el archivo para comprobar que quedó completo y nunca escribe encima de uno existente.
- **Restaurar una copia.** *Ajustes › Restaurar copia de seguridad* muestra la fecha y el contenido de la copia antes de aplicarla. Reemplaza los datos actuales (no los mezcla) y vuelve a programar los recordatorios de deudas. Los datos actuales solo se reemplazan después de guardar una copia de ellos y de comprobar que los nuevos son idénticos a los del archivo; si algo falla, quedan como estaban.
- **Deshacer una restauración.** Si elegiste el archivo equivocado, *Ajustes › Deshacer la última restauración* vuelve a los datos anteriores.
- **Bloqueo de la app, opcional.** Pide tu huella o el PIN del teléfono al abrir FlowTa y al volver después de un minuto. Viene apagado y se activa en Ajustes.
- **Acerca de.** Al final de Ajustes, toca la versión para ver el autor y el enlace al repositorio.
- Se quitó *Cerrar sesión* del perfil: FlowTa no tiene cuentas de usuario y el botón solo volvía al inicio.

Actualiza encima de la 1.6.x sin perder datos: no hay cambio de esquema.

## Novedades en 1.6.1

- **Salida más suave de la pantalla de inicio.** Al abrir la app, la billetera ahora se desvanece junto con el fondo en vez de quedarse encima de la app y desaparecer de golpe.

Actualiza encima de la 1.6.0 sin perder datos: no hay cambio de esquema.

## Novedades en 1.6.0

- **Ícono nuevo.** Una moneda blanca y plana con el signo $ sobre fondo negro, en el mismo estilo que MiCuadre. En Android 13 o superior también se adapta a los colores del tema.
- **Pantalla de inicio nueva.** En Android 12 o superior, al abrir la app la moneda cae girando dentro de una billetera, la solapa se cierra y el broche verde destella. Sigue el tema claro u oscuro del sistema.

Actualiza encima de la 1.5.x sin perder datos: no hay cambio de esquema.

## Novedades en 1.5.0

- **Modo oscuro nuevo.** El tema oscuro usa la paleta nocturna de MiCuadre: fondo negro verdoso, superficies y bordes suaves y acentos menta en pestañas, botones, interruptores y barras de progreso. Las transferencias siguen en lavanda para no confundirse con los ingresos. El tema claro no cambia.
- **Ícono nuevo.** Una F de trazo redondeado cuyo brazo central termina en una moneda menta con el signo $. En Android 13 o superior también se adapta a los colores del tema.
- **Pantalla de inicio animada.** En Android 12 o superior, al abrir la app la F se dibuja y, cuando termina, aparece la moneda. Sigue el tema claro u oscuro del sistema.

Actualiza encima de la 1.4.x sin perder datos: no hay cambio de esquema.

## Novedades en 1.4.1

- En el inicio, los aportes y los retiros de metas ya no se juntan en la misma burbuja agrupada. Antes, un retiro seguido de aportes sumaba su monto al total del grupo como si fuera un aporte.

## Novedades en 1.4.0

- **Metas de ahorro.** Cada meta es su propia alcancía, aparte de tus cuentas: nombre, cuánto quieres ahorrar y fecha límite opcional. Desde *Perfil › Mis Metas* ves el total ahorrado y entras a cada meta, con su anillo de avance y sus movimientos.
- **Aportar y retirar.** Aportar saca el dinero de la cuenta que elijas (Nequi, Efectivo…) y lo guarda en la meta; retirar lo devuelve a la cuenta que elijas. No se puede aportar más de lo que tiene la cuenta ni retirar más de lo que tiene la meta. Al eliminar una meta con dinero eliges a qué cuenta vuelve.
- **Cuánto guardar al mes.** Si la meta tiene fecha límite, FlowTa te dice cuánto ahorrar cada mes para llegar a tiempo.
- **En el inicio.** Cada aporte o retiro aparece como una burbuja verde azulada en el centro, con la ruta (*Nequi → Meta: Viaje*).
- **Capital Total con o sin metas.** Nuevo interruptor en Ajustes, *Incluir metas en el Capital Total* (encendido por defecto). Si lo apagas, el Capital Total del perfil y el balance del inicio muestran solo lo de tus cuentas; dentro de *Mis Metas* los montos se ven siempre. Las cuentas de ahorros siguen igual, como ahorro general.
- El botón *Guardar deuda* ya no queda pegado a la barra de navegación por gestos.

Actualiza encima de la 1.3.x sin perder datos: no hay cambio de esquema.

## Novedades en 1.3.1

- El botón *Abonar* del detalle de una deuda ya no queda pegado a la barra de navegación por gestos.
- La tarjeta de *Apps conectadas* en Perfil queda alineada: *Desconectar* se ajusta al borde derecho y los márgenes coinciden con la tarjeta de deudas.

## Novedades en 1.3.0

- **Deudas.** Registra lo que debes, cada deuda por separado: nombre, a quién le debes, monto total y fecha límite opcional. Desde *Perfil › Mis Deudas* ves el total que debes y entras a la lista, con su barra de avance y el próximo pago.
- **Abonos.** Cada abono sale de una cuenta, baja su saldo y aparece en el inicio como un gasto de la categoría *Deudas* (se crea sola). Hay atajos para repetir el último abono o pagar todo, y la deuda queda *Saldada* al llegar a cero.
- **Recordatorios de pago.** Opcionales al crear la deuda o después: una vez, cada semana o cada mes, a la hora que elijas. Al tocar la notificación se abre la deuda, y el recordatorio se apaga solo al saldarla o eliminarla. Android pide permiso para mostrar notificaciones; si lo niegas, la deuda se guarda igual.
- **Reiniciar una cuenta conserva los abonos.** Si reinicias una cuenta desde la que abonaste, los abonos siguen registrados en la deuda (cuenta, monto y fecha) y el saldo de la deuda no cambia.
- **Tema oscuro.** La hora y la batería de la barra de estado se ven claras cuando FlowTa está en tema oscuro, aunque el teléfono esté en tema claro.

Actualiza encima de la 1.2.0 sin perder datos: la base pasa a la versión 3 (agrega las tablas de deudas y abonos) y los datos existentes se conservan.

## Novedades en 1.2.0

- **Burbujas agrupadas.** Varios movimientos seguidos del mismo tipo se juntan en una burbuja con la cantidad (×N), el total, las categorías y el rango de fechas; al tocarla se despliega.
- **Métricas nuevas.** Períodos de calendario (Día, Semana, Mes, Año) con flechas para ir hacia atrás. Día muestra el neto; Semana compara con la semana anterior y deja tocar cada día para ver su ingreso y su gasto; Mes y Año muestran el anillo de ahorro, los gastos por categoría y los ingresos por fuente. Cada categoría tiene su propio color, igual en todas las vistas.
- **Historial más claro.** Cada mes y cada semana muestran ingresos, gastos y una sola barra con qué parte de lo ganado se gastó (en rojo si se gastó más de lo ganado).
- **Montos más cómodos.** El separador de miles aparece dentro del campo mientras escribes, y pegar montos con separadores o decimales ya no los altera.
- **Barra inferior.** "Registrar transacción..." queda por encima de la barra de navegación por gestos de Android.

Actualiza encima de la 1.1.0 sin perder datos: el esquema de la base no cambia y la conexión con MiCuadre se mantiene.

## Novedades en 1.1.0

- **Integración con MiCuadre.** Las carreras que termines en [MiCuadre](https://github.com/J4x0-o2/Mi_Cuadre_App) entran solas como ingresos: eliges el tipo de ingreso y una cuenta para las carreras en efectivo y otra para las de transferencia. Reenviar una carrera nunca la duplica, y desde *Perfil › Apps conectadas* ves la conexión y puedes desconectarla.
- **Ícono temático.** El ícono es vectorial y se adapta a los colores del tema de Android 13 o superior.
- **Firma de release.** La app se firma con el mismo certificado que MiCuadre.

## Qué hace

- **Registro en burbujas.** Ingresos, gastos y transferencias entre cuentas desde una sola hoja con tres pestañas. Cada movimiento tiene categoría, nota opcional y, en los ingresos, una fuente.
- **Burbujas agrupadas.** Dos o más movimientos seguidos del mismo tipo se juntan en una sola burbuja con la cantidad (×N), el total, las categorías y el rango de fechas. Al tocarla se despliega y muestra cada movimiento.
- **Cuentas y metas de ahorro.** Efectivo, cuenta bancaria, billetera digital, ahorros u otra. Las cuentas de ahorros pueden tener una meta con barra de progreso. El saldo se actualiza con cada movimiento.
- **Metas de ahorro.** Alcancías con un objetivo, aparte de tus cuentas: aportas desde cualquier cuenta, retiras a la que quieras y ves cuánto te falta y cuánto guardar al mes para llegar a la fecha límite.
- **Métricas por día, semana, mes y año.** Períodos de calendario con flechas para ir hacia atrás:
  - *Día:* el neto del día.
  - *Semana:* neto con la variación frente a la semana anterior, ingresos y gastos, barras por día (al tocar un día se ve su ingreso y su gasto), gastos por categoría, promedio diario, día más caro y porcentaje de ahorro.
  - *Mes y año:* neto, anillo de ahorro, gráfico de gastos por categoría e ingresos por fuente.
  - Cada categoría conserva el mismo color en todas las vistas.
- **Historial por semana, mes y año.** Neto anual, desglose por mes y, al abrir un mes, desglose por semana (lunes a domingo). Cada tarjeta muestra ingresos, gastos y una barra con qué parte de lo ganado se gastó; si se gastó más de lo ganado, la barra se pone roja y dice por cuánto. Los límites se calculan con la fecha local del dispositivo.
- **Montos según la moneda.** El separador de miles aparece dentro del campo mientras escribes (`373929` → `373,929`). En COP, `5.000` y `5,000` significan cinco mil; al pegar un monto con decimales en COP se descartan los decimales, y en USD/EUR se reconocen formatos como `1,234.56` y `1.234,56`.
- **Deudas y abonos.** Cada deuda lleva su saldo, su historial de abonos y un recordatorio de pago opcional (una vez, semanal o mensual). Los abonos salen de una cuenta y se registran como gastos de la categoría *Deudas*.
- **Reiniciar una cuenta.** Borra los movimientos de una cuenta y la deja con el saldo inicial que indiques; los abonos a deudas hechos desde ella se conservan.
- **Borrar todos los datos.** Desde Ajustes, con confirmación escribiendo `BORRAR`; la app queda como recién instalada.
- **Copias de seguridad.** Exporta todos los datos a un archivo en el lugar que elijas, con contraseña opcional, y restáuralos en el mismo teléfono o en otro.
- **Bloqueo opcional.** Huella o PIN del teléfono al abrir la app.
- **Ajustes.** Tema claro u oscuro y moneda COP, USD o EUR.
- **Integración con MiCuadre.** MiCuadre puede registrar en FlowTa, como ingreso, cada carrera terminada. Al conectarla eliges el tipo de ingreso y una cuenta para las carreras en efectivo y otra para las de transferencia. Las apps conectadas se ven y se desconectan desde Perfil.
- **Sin conexión.** La app no declara permiso de internet; no hay cuentas de usuario ni servidores.

## Stack técnico

| Área | Tecnología |
|------|------------|
| Lenguaje | Kotlin 2.0.0 |
| UI | Jetpack Compose con Material 3 (BOM 2024.09.00) y Navigation Compose |
| Inyección de dependencias | Hilt 2.51.1 |
| Base de datos | SQLDelight 2.0.2 (SQLite) |
| Preferencias | DataStore Preferences |
| Tareas en segundo plano | WorkManager |
| Asincronía | Coroutines y Flow |
| Pruebas | JUnit 4, MockK, Turbine y el driver SQLite de SQLDelight |
| Build | Android Gradle Plugin 8.5.0, KSP 2.0.0-1.0.24, Gradle 9.2.1 |
| Plataforma | `minSdk` 29, `targetSdk` y `compileSdk` 35, Java/Kotlin 17 |

Los gráficos de Métricas se dibujan con `Canvas` de Compose, sin librerías de gráficos.

> No actualizar AGP a 9.x: SQLDelight 2.x usa una API que AGP 9 eliminó.

## Arquitectura

Organización por funcionalidad (*feature-first*). Cada feature separa `domain`, `data` y `presentation`, y la presentación usa MVI manual: un `State` inmutable, `Intent` para las acciones del usuario y `Effect` para eventos de una sola vez (snackbars, navegación).

```
app/src/main/java/com/j4x/flowta/
├── FlowTaApp.kt, MainActivity.kt
├── core/
│   ├── data/            # base de datos, tiempo (DayTicker), WorkManager
│   ├── domain/          # modelos compartidos (moneda), contratos de tiempo y trabajo
│   ├── presentation/    # tema, navegación, componentes, formato y parseo de montos
│   └── receiver/        # BootReceiver
├── di/                  # módulos Hilt: base de datos, repositorios, tiempo, trabajo
└── feature/
    ├── accounts/        # cuentas, detalle, reinicio de cuenta
    ├── transactions/    # pantalla principal, registro y detalle de movimientos
    ├── transfers/       # transferencias entre cuentas
    ├── types/           # categorías de ingreso, gasto y transferencia
    ├── metrics/         # métricas y gráficos
    ├── history/         # historial semanal, mensual y anual
    ├── profile/         # perfil: capital total, cuentas y categorías
    ├── settings/        # tema, moneda, borrado de datos, acerca de
    ├── backup/          # copias de seguridad: formato, cifrado, exportar y restaurar
    ├── lock/            # bloqueo opcional con huella o PIN del teléfono
    ├── integration/     # ingresos de apps hermanas (MiCuadre): provider, conexión, apps conectadas
    ├── debts/           # deudas, abonos y recordatorios de pago (WorkManager)
    └── goals/           # metas de ahorro: alcancías con aportes y retiros desde las cuentas
```

- Los casos de uso exponen un único método público (`operator fun invoke`).
- Los repositorios son interfaces de dominio con implementación en `data`; los mappers convierten filas de SQLDelight a modelos de dominio.
- Las hojas modales (`ModalBottomSheet`) son estado local de cada pantalla, no rutas de navegación.
- El historial y las métricas agrupan por fecha local en Kotlin (`HistoryAggregator`, `MetricsAggregator` y `MetricsPeriod`, dominio puro) y no en SQL.
- La agrupación de burbujas del inicio es una función pura (`groupFeed`) separada de la pantalla.
- El próximo aviso de cada recordatorio lo calcula una función pura (`DebtReminderTrigger`) y se programa como un trabajo único de WorkManager por deuda; un mensual del día 31 avisa el último día de los meses más cortos.
- Las copias son un JSON con número de versión (`BackupCodec`); con contraseña, el contenido va cifrado con AES-256-GCM y una clave derivada con PBKDF2. Se validan completas antes de tocar los datos y se restauran en una sola transacción, que se revierte si lo guardado no coincide con la copia. `RestoreJournal` guarda antes los datos reemplazados y permite terminar al abrir la app una restauración interrumpida. Al agregar una tabla o una columna, inclúyela en `BackupTables`; si una versión anterior de la app no podría leer el archivo, sube `BackupCodec.VERSION`.
- Los colores de categorías se asignan por el orden de creación de las categorías, no por hash, para que nunca se repitan entre categorías (hasta 12) y sean estables entre pantallas.

## Compilar y ejecutar

Requisitos: Android Studio reciente (incluye el JDK 17 que usa el proyecto) y un dispositivo o emulador con Android 10 (API 29) o superior.

```bash
./gradlew assembleDebug          # genera app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest      # pruebas unitarias
./gradlew connectedDebugAndroidTest  # pruebas instrumentadas (emulador o dispositivo conectado)
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

En Windows usa `gradlew.bat` o ejecuta los comandos desde Git Bash. También puedes abrir la carpeta en Android Studio y ejecutar la configuración `app`.

**Pruebas instrumentadas.** Viven en `app/src/androidTest` y recorren la app real a través de `MainActivity` (Compose UI Test + Hilt). Usan una base en memoria (`TestDatabaseModule`) y una carpeta de preferencias temporal (`HiltTestRunner`), así que no leen ni escriben tus datos. Ojo: `connectedDebugAndroidTest` **desinstala la app al terminar**, lo que borra los datos del dispositivo. Si los quieres conservar, respáldalos antes con `adb exec-out run-as com.j4x.flowta cat databases/flowta.db > flowta.db` (usa `exec-out`, no `shell`, o el archivo se corrompe) y restáuralos después.

**Cambios de esquema.** El esquema está versionado (versión 3, snapshots `app/src/main/sqldelight/databases/1.db` a `3.db`, migraciones en `app/src/main/sqldelight/migrations/`) y las migraciones se verifican con `./gradlew verifySqlDelightMigration`. Antes de tocar un `.sq`, sigue el procedimiento de la sección *Migraciones* de [`CLAUDE.md`](CLAUDE.md).

**Build de release.** El release se firma con la misma llave que MiCuadre, porque la integración usa un permiso de nivel `signature`. Configura en `local.properties` (no se versiona) `FLOWTA_KEYSTORE_FILE`, `FLOWTA_KEYSTORE_PASSWORD`, `FLOWTA_KEY_ALIAS` y `FLOWTA_KEY_PASSWORD`, o las variables de entorno del mismo nombre. Si no hay ninguna, el APK sale sin firmar; si solo hay algunas, `assembleRelease` falla antes de compilar y dice cuáles faltan.

**Nota para Windows.** El módulo `tools/sqlite-worker-shim` solo participa en el build (no va en el APK): evita que `sqlite-jdbc` intente extraer su librería nativa en `C:\Windows` cuando Gradle 9 ejecuta las tareas de SQLDelight. Los detalles están en `CLAUDE.md`.

## Datos y privacidad

Toda la información (cuentas, movimientos, categorías y preferencias) se guarda únicamente en el dispositivo, en una base SQLite y en DataStore. La app no pide permiso de internet, no envía datos a ningún servicio y no requiere registro. La integración con MiCuadre es local, entre apps del mismo teléfono: solo una app firmada con la misma llave puede registrar ingresos, y únicamente después de que la conectes. Las copias de seguridad solo salen del teléfono si eliges guardarlas en una nube. Los recordatorios de deudas son notificaciones locales programadas en el propio teléfono. *Borrar todos los datos* en Ajustes elimina todo (incluidas deudas y recordatorios) y restablece las preferencias.

## Estado y próximos pasos

La app es funcional y está cubierta por pruebas unitarias: registro de movimientos, cuentas, metas de ahorro, deudas con abonos y recordatorios, métricas, historial, reinicio y borrado de datos, copias de seguridad y bloqueo. Las pruebas instrumentadas cubren de punta a punta crear una cuenta y registrar un gasto, y crear una meta, aportar, retirar y apagar las metas del Capital Total. La integración con MiCuadre está completa desde FlowTa 1.1.0 y MiCuadre 1.4.0, probada de punta a punta en emulador.
