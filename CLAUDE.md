# NotariaX Móvil ("Digi Notas") — contexto para agentes

App Android (Kotlin + Jetpack Compose + Material 3, MVVM) que es un **MVP académico** (DSY1105, Duoc UC) para **NotariaX**: gestión y seguimiento de trámites notariales digitales (firma simple, avanzada y notariada, siempre simuladas). El objetivo actual es dejarla vistosa, robusta y vendible a NotariaX.

> **Hoja de ruta:** [`docs/PLAN_MEJORA_NOTARIAX.md`](docs/PLAN_MEJORA_NOTARIAX.md). Trabajar fase por fase y tarea por tarea, en orden, y marcar `[x]` cada tarea al terminarla.
> **Skills del proyecto:** `.claude/skills/` (empezar siempre por `notariax-conventions`; el índice está en `.claude/skills/README.md`).

## Reglas absolutas

1. **El agente hace el push, solo a `rangel` y con la cuenta de GitHub del dueño** (`danielrangelksh`, guardada en Git Credential Manager; si desde la terminal del agente no autentica, se corre `git push origin rangel` en la terminal de Android Studio). Prohibido `--force`, push a `main` u otra rama, y crear o fusionar PRs (`gh pr ...` / `gh repo ...`). Decisión del dueño, 03-12-2026.
2. **Push tras cada tarea** (regla 2.1 del plan): solo si `./gradlew testXanoDebugUnitTest testDemoDebugUnitTest` y `./gradlew assembleDebug` pasan, `git status` está limpio (salvo `.idea/`) y la autoría está verificada (regla 7). Después del push, informar al usuario con el resumen "✅ PUSH HECHO" (rama, commits, verificación).
3. **Datos 100 % ficticios:** ningún RUT, nombre, teléfono, dirección, firma, certificado o dato biométrico real. Datos semilla claramente inventados (`Empresa Demo SpA`, correos `@notariax.test`, RUT con dígito verificador válido pero ficticio).
4. **Todo lo externo se simula** (e-token, firma avanzada, certificados, biometría, pagos, videollamada) con el aviso visible `SimulationBanner`: "Simulación — MVP académico". No se captura ni guarda biometría.
5. **No romper el backend Xano existente** (`auth/*`, `procedure`, `documento`): lo nuevo se agrega y se documenta en `docs/xano-endpoints.md`.
6. Si una tarea tiene una decisión marcada con ❓ en el plan, **parar y preguntar al equipo**; no inventar.
7. **Autoría de los commits: solo `danielrangelksh <da.rangel@duocuc.cl>`.** Hacer los commits con esa identidad (`git -c user.name="danielrangelksh" -c user.email="da.rangel@duocuc.cl" commit ...`). Prohibido poner a Claude como autor, committer o coautor: nada de `Co-Authored-By`, `Claude-Session` ni otras líneas de atribución en los mensajes. Antes de hacer push, verificar con `git log origin/rangel..HEAD --format='%an <%ae> | %cn'` y `git log origin/rangel..HEAD --format=%B | grep -i 'co-authored\|claude-session'` (debe salir vacío).
8. Dependencias nuevas solo vía `gradle/libs.versions.toml`, justificando en el commit qué aportan.

## Comandos

```bash
./gradlew testXanoDebugUnitTest testDemoDebugUnitTest   # pruebas unitarias de los dos flavors (JUnit4 + MockK)
./gradlew assembleDebug       # compila el APK debug
./gradlew ktlintCheck lintDemoDebug   # estilo (ktlint + reglas Compose) y Android Lint; fallan solo con problemas nuevos
./gradlew ktlintFormat        # corrige el formato automáticamente
./gradlew createDemoDebugUnitTestCoverageReport   # cobertura JaCoCo → app/build/reports/coverage/test/demo/debug/
./gradlew connectedDemoDebugAndroidTest           # pruebas de UI (app/src/androidTestDemo), con teléfono conectado
```
Los problemas que ya existían están en `app/config/ktlint/baseline.xml` y `app/lint-baseline.xml`; no agregar entradas nuevas a mano.
La app tiene dos *flavors*: `xano` (servidor real) y `demo` (todo en memoria con datos ficticios, funciona sin internet; usuarios `cliente.demo@notariax.test`, `empresa.demo@notariax.test`, `notario.demo@notariax.test`, `admin.demo@notariax.test`, clave `demo1234`). `assembleDebug` compila los dos flavors; `testDebugUnitTest` ya no existe como tarea única (es ambigua), hay que nombrar el flavor. También existen `./gradlew assembleDemoDebug` y `./gradlew assembleXanoDebug`. Cada flavor define su `crearContenedor(context)` en `src/<flavor>/`. Ejecutar los dos comandos de arriba después de cada tarea; no dejar la app sin compilar ni tests en rojo.

## Stack

Kotlin 2.2.10 · Compose (BOM 2026.02.01) · Material 3 · AGP 9.2.1 · compileSdk/targetSdk 37 · minSdk 26 · Navigation Compose 2.9.8 · Room 2.8.4 (sesión + token) · Retrofit 2.9.0 + Gson contra Xano · JUnit4 + MockK.

## Estructura (paquete actual `cl.duoc.myapplication`, ver plan F1-T4)

```
app/src/main/java/cl/duoc/myapplication/
├── MainActivity.kt
├── data/{local, remote, repository}   # Room, Retrofit (ApiService), repositorios
├── model/                             # modelos de dominio, UiState, DTOs de la API
├── navigation/AppNavigation.kt        # rutas String (se migrará a rutas tipadas, F0-T7)
├── ui/{components, screen, theme}     # Compose
├── validation/Validator.kt            # RUT, correo, etc.
└── viewmodel/                         # un ViewModel por pantalla
app/src/test/                          # pruebas unitarias
docs/                                  # plan, endpoints Xano, caso (PDF)
.claude/skills/                        # skills para agentes
```
Capas objetivo: `ui/` → `viewmodel/` → `domain/` (modelos, `ProcedureStateMachine`) → `data/`.

## Convenciones

- **Idioma:** textos de UI, comentarios y commits en español.
- **Arquitectura:** MVVM; `data class XxxUiState` inmutable expuesta como `StateFlow`; eventos de una sola vez por `Channel`/`SharedFlow`. ViewModels reciben repositorios **por constructor** (nada de `AppDatabase.instancia!!` ni `= RepositoryImpl()` por defecto). Repositorios devuelven `Result<T>` con mensajes de error comprensibles en español.
- **Estados del trámite:** `BORRADOR, PENDIENTE_FIRMA, ENVIADO, EN_REVISION, OBSERVADO, APROBADO, FINALIZADO, RECHAZADO, CANCELADO`; toda transición pasa por `ProcedureStateMachine` y genera un evento de historial.
- **Fechas:** `Instant`/`Long`, formateadas en la UI con zona `America/Santiago`.
- **UI:** `dynamicColor = false`; prohibido `Color(0x...)` fuera de `ui/theme/`; componentes reutilizables con prefijo `Nx` en `ui/components/`, cada uno con `@Preview` claro/oscuro. Marca: dorado `#D8B274` sobre `#0A0A0A`, Playfair Display (títulos) + Montserrat (cuerpo).
- **Accesibilidad mínima:** `contentDescription` en íconos, áreas táctiles ≥ 48 dp, contraste AA, fuente al 200 %.
- **Commits:** pequeños, un commit por tarea como mínimo, con prefijo `feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `style:` y el ID de tarea (ej. `feat(F2-T5): pantalla de detalle del trámite`). Rama de trabajo local: `rangel` (o `feat/<id-tarea>`).
- **Pruebas:** toda lógica nueva lleva su test; `kotlinx-coroutines-test` y Turbine para Flows.
