---
name: notariax-conventions
description: Convenciones obligatorias del proyecto NotariaX Móvil (Digi Notas). Úsala SIEMPRE antes de crear o modificar pantallas, componentes, ViewModels, repositorios, datos de prueba o textos de la app en este repositorio, y al trabajar cualquier tarea de docs/PLAN_MEJORA_NOTARIAX.md.
---

# Convenciones NotariaX Móvil

App Android (Kotlin + Jetpack Compose + Material 3, MVVM) que es un **MVP académico** (DSY1105, Duoc UC) para NotariaX: gestión y seguimiento de trámites notariales digitales. La hoja de ruta está en `docs/PLAN_MEJORA_NOTARIAX.md`: sigue sus fases en orden y marca `[x]` cada tarea terminada.

## 1. Reglas no negociables del caso

- **Solo datos ficticios.** Nunca uses RUT, nombres, teléfonos, direcciones, firmas, certificados, tokens ni datos biométricos reales. Los datos semilla deben verse inventados ("Empresa Demo SpA", correos `@notariax.test`, RUT generados con dígito verificador válido).
- **Todo lo externo se simula:** firma electrónica avanzada, e-token, certificados digitales, biometría, pagos, videollamada. Toda pantalla simulada muestra el componente `SimulationBanner` ("Simulación — MVP académico").
- **No se captura ni almacena biometría.** La verificación facial es una animación o mock; no se guardan imágenes del rostro.
- **No romper los endpoints Xano existentes** (`auth/*`, `procedure`, `documento`). Lo nuevo se agrega y se documenta en `docs/xano-endpoints.md`.

## 2. Marca (tomada de notariax.cl, adaptada a móvil)

| Token | Valor | Uso |
|---|---|---|
| bgPrimary | `#0A0A0A` | Fondo oscuro, splash |
| bgSecondary | `#111111` | Superficies oscuras |
| gold | `#D8B274` | `primary`, botones principales, acentos |
| goldLight | `#E8D5A3` | `primaryContainer`, estados presionados |
| cream | `#F4F0E8` | Texto sobre oscuro; fondo en tema claro |
| textSecondary | `#A6A6A6` | Metadatos, subtítulos |
| border | `#D8B274` al 15 % | Bordes de tarjetas |

- Títulos: **Playfair Display**. Cuerpo y botones: **Montserrat** (o Roboto).
- `dynamicColor = false`. Tema oscuro "noir & gold" como principal, tema claro igual de cuidado.
- **Prohibido** `Color(0x...)` fuera de `ui/theme/`. Usa `MaterialTheme.colorScheme` y los tokens del tema.
- Componentes reutilizables con prefijo `Nx` en `ui/components/` (`NxPrimaryButton`, `NxTextField`, `NxCard`, `StatusChip`, `Timeline`, `StepIndicator`, `EmptyState`, `ErrorState`, `SimulationBanner`). Antes de crear UI nueva, reutiliza estos.
- Cada componente nuevo lleva `@Preview` en claro y oscuro.

## 3. Arquitectura

- Capas: `ui/` (screens, components, theme) → `viewmodel/` → `domain/` (modelos, `ProcedureStateMachine`) → `data/` (`remote/`, `local/`, `repository/`).
- ViewModels reciben repositorios **por constructor** (nada de `AppDatabase.instancia!!` ni `= RepositoryImpl()` como valor por defecto).
- Estado de pantalla: `data class XxxUiState` inmutable expuesta como `StateFlow`; eventos de una sola vez por `Channel`/`SharedFlow`.
- Repositorios devuelven `Result<T>` con mensajes de error en español y comprensibles para el usuario.
- Los cambios de estado de un trámite pasan **siempre** por `ProcedureStateMachine` y generan un evento de historial.
- Estados: `BORRADOR, PENDIENTE_FIRMA, ENVIADO, EN_REVISION, OBSERVADO, APROBADO, FINALIZADO, RECHAZADO, CANCELADO`.
- Fechas como `Instant`/`Long`; formatear en la UI con zona `America/Santiago`.
- Dependencias nuevas solo vía `gradle/libs.versions.toml`.

## 4. Estilo

- Textos de UI, comentarios y mensajes de commit **en español**.
- Commits pequeños con prefijo: `feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `style:`, y el ID de tarea del plan (ej. `feat(F2-T5): pantalla de detalle del trámite`).
- **Autoría:** todos los commits van con autor y committer `danielrangelksh <da.rangel@duocuc.cl>`. Nunca poner a Claude como autor ni coautor: sin `Co-Authored-By`, `Claude-Session` ni líneas de atribución en mensajes de commit ni de PR.
- Trabajar en local en la rama `rangel` o en `feat/<id-tarea>`. Solo commits locales.
- ⛔ **NUNCA hacer push** a ninguna rama, ni crear/fusionar PRs, ni ejecutar comandos que modifiquen el remoto (`git push`, `gh pr ...`). Solo el usuario hace push. Cuando haya un punto seguro (fase terminada, cambio que el equipo necesita, o antes de un cambio riesgoso) y los tests y el build pasen, detenerse y entregar el aviso **"✅ LISTO PARA PUSH"** con rama, hash y mensaje del commit, commits incluidos (`git log origin/rangel..HEAD --oneline`), tareas cubiertas y comando sugerido, según el formato de la regla 2.1 de `docs/PLAN_MEJORA_NOTARIAX.md`. No seguir con la siguiente fase hasta que el usuario confirme el push.

## 5. Verificación obligatoria tras cada cambio

```bash
./gradlew testXanoDebugUnitTest testDemoDebugUnitTest
./gradlew assembleDebug
```
(Cuando existan los flavors del plan: `testDemoDebugUnitTest` y `assembleDemoDebug`.)
No dejes la app sin compilar ni tests en rojo. Si agregas lógica, agrega su test (JUnit + MockK; `kotlinx-coroutines-test` y Turbine para Flows).

## 6. Accesibilidad mínima

`contentDescription` en íconos e imágenes, áreas táctiles ≥ 48 dp, contraste AA, soporte de fuente al 200 %.

## 7. Otras skills instaladas en este repo

Consulta `.claude/skills/README.md` para saber qué skill de Android usar en cada fase (edge-to-edge, agp-9-upgrade, r8-analyzer, compose-*, android-testing, etc.).
