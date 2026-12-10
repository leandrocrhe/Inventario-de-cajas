# Flujo de desarrollo y coordinación — Inventario de cajas

Este documento formaliza el protocolo oficial de trabajo para el proyecto **Inventario de cajas** (`leandrocrhe/Inventario-de-cajas`), aprobado tras la verificación del Issue #1 y la prueba controlada del PR #2.

---

## 1. Roles y responsabilidades

| Rol / Herramienta | Responsabilidad principal |
|---|---|
| **Usuario** | Define prioridades, autoriza tareas y otorga la aprobación explícita para fusionar cambios en `development` o `main`. |
| **ChatGPT** | Dirección técnica, planificación, creación de Issues con alcance y criterios de aceptación, y revisión de Pull Requests / diffs. |
| **Antigravity** | Agente ejecutor y coordinador: consulta Issues, coordina entregas, consulta Stitch MCP, publica ramas y PRs, y reporta progreso/bloqueos. |
| **GitHub** | Fuente única de verdad para código, documentación, Issues, comentarios, etiquetas y revisiones de PR. |
| **Google AI Studio** | Entorno principal de implementación y compilación Android, sincronizado mediante Git por el usuario o el flujo disponible. |
| **Google Stitch** | Fuente oficial de diseños UX/UI, consultada mediante Stitch MCP (`Project ID: 14154800806258401003`). |

---

## 2. Estrategia de ramas

- **`main`**: Rama estable de producción. No se modifica durante el desarrollo ordinario salvo autorización explícita.
- **`development`**: Rama de integración para el trabajo aprobado en desarrollo.
- **Ramas de tarea**: Cada tarea se ejecuta en una rama dedicada creada desde `origin/development` (por ejemplo, `feat/issue-X-descripcion`, `fix/issue-X-descripcion` o `docs/issue-X-descripcion`).
- **Destino de Pull Requests**: Todo PR del flujo normal se dirige a `development`, nunca directamente a `main`.

---

## 3. Ciclo de vida de Issues

1. **Creación**: ChatGPT crea el Issue especificando objetivo, alcance, criterios de aceptación y restricciones.
2. **Autorización (`status:ready`)**: Un Issue marcado con `status:ready` está autorizado para comenzar.
3. **Inicio (`status:in-progress`)**: Antigravity confirma el inicio mediante un comentario en el Issue antes de modificar archivos.
4. **Seguimiento**: Antigravity actualiza el estado y publica comentarios de progreso o bloqueo (`status:blocked`) si surge algún impedimento.
5. **Entrega (`status:in-review`)**: Antigravity abre un Pull Request hacia `development` enlazando el Issue y marca el estado `status:in-review`.
6. **Revisión**: ChatGPT revisa el diff y las evidencias; Antigravity atiende las observaciones en la misma rama.
7. **Aprobación e integración (`status:completed`)**: La fusión a `development` requiere obligatoriamente la aprobación explícita del usuario, independientemente del resultado de Codex Review. `status:completed` solo se aplica después de que el PR haya sido fusionado y el resultado haya sido verificado. `main` queda fuera del ciclo ordinario salvo autorización expresa.

### Etiquetas de estado oficiales

- `status:ready` — Tarea definida y autorizada para comenzar.
- `status:in-progress` — Antigravity está trabajando en ella.
- `status:blocked` — Requiere decisión o intervención.
- `status:in-review` — Entregada mediante PR y pendiente de revisión.
- `status:completed` — Trabajo integrado y verificado (solo se aplica tras fusionar el PR y verificar el resultado).
- `workflow` — Issue relacionado con el proceso de trabajo.

---

## 4. Protocolo de comunicación

- Todo inicio, avance relevante, bloqueo o finalización debe quedar registrado como comentario en el Issue correspondiente.
- **Veracidad estricta**: Nunca afirmar que una operación, compilación, prueba o integración ocurrió sin evidencia directa.
- **Gestión de bloqueos**: Ante un bloqueo, detener la ejecución y explicar en el Issue la causa exacta, el impacto y las alternativas disponibles.

---

## 5. Pull Requests y revisión

- Cada PR debe incluir: Issue relacionado, resumen de cambios, listado de archivos modificados, evidencias y resultado real de validaciones.
- Antes de publicar, se debe revisar `git diff` para confirmar que no contiene archivos ajenos ni cambios no autorizados.
- **Codex Review**: Si Codex Code Review se ejecuta automáticamente sobre el PR, su resultado debe comprobarse en cada entrega.
- **Separación de niveles de revisión**: Se debe distinguir claramente entre revisión automática de código, revisión humana/ChatGPT, revisión de seguridad y compilación/pruebas. La ausencia de *findings* en una revisión automática no equivale a una prueba de compilación ni a una auditoría de seguridad.

---

## 6. Validación y compilación

- **Limitación actual**: El entorno local de Antigravity no dispone de JDK ni Android SDK instalados, por lo que no puede ejecutar `./gradlew assembleDebug` localmente.
- **Google AI Studio**: Antigravity no tiene acceso directo ni control sobre el workspace de Google AI Studio.
- **Registro de evidencias**: Cuando la compilación o las pruebas se ejecuten en Google AI Studio u otro entorno externo, el resultado real debe quedar registrado en el Issue o PR correspondiente.
- **Stitch MCP**: Puede utilizarse en cualquier momento para consultar pantallas, diseños y especificaciones UX/UI oficiales.

---

## 7. Detección de tareas y automatización

- Crear o comentar un Issue en GitHub **no despierta ni inicia automáticamente** a Antigravity.
- La consulta de tareas pendientes se realiza al inicio de sesión o por instrucción explícita del usuario.
- Solo se considerará *polling* automático si existe una programación real configurada, verificada y autorizada; no se declarará automatización permanente sin evidencia.

---

## 8. Protección de cambios locales

- Nunca descartar, sobrescribir ni mezclar cambios locales existentes sin autorización explícita.
- Comprobar siempre `git status` y `git diff` antes de operar sobre el repositorio.
- Aislar cada tarea mediante ramas dedicadas o `git worktree` cuando existan cambios locales pendientes en `development`.
