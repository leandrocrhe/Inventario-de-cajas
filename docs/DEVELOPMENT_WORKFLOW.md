# Flujo de desarrollo y coordinación — Inventario de cajas

Este documento formaliza el protocolo oficial de trabajo para el proyecto **Inventario de cajas** (`leandrocrhe/Inventario-de-cajas`), aprobado tras la verificación del Issue #1 y la prueba controlada del PR #2.

---

## 1. Roles y responsabilidades

| Rol / Herramienta | Responsabilidad principal |
|---|---|
| **Usuario** | Define prioridades, autoriza tareas y otorga la aprobación explícita para fusionar cambios en `development` o `main`. |
| **ChatGPT** | Dirección técnica, planificación, creación de Issues con alcance y criterios de aceptación, y revisión de Pull Requests / diffs. |
| **Antigravity (ejecutor opcional A)** | Agente ejecutor cuando está disponible: puede consultar Issues y Stitch, implementar, publicar ramas/commits/PRs y reportar avances. Su disponibilidad no es un requisito para continuar el proyecto. |
| **ChatGPT + Composio** | Orquestación técnica, consulta directa de Stitch, inspección de GitHub, preparación de especificaciones/prompts, revisión independiente de diffs y coordinación del flujo alternativo. |
| **Google AI Studio (ejecutor B)** | Entorno principal de implementación y compilación Android. Recibe prompts preparados por ChatGPT; el usuario transfiere los cambios a una rama GitHub y aporta evidencia de validación. |
| **GitHub** | Fuente única de verdad para código, documentación, Issues, comentarios, etiquetas, ramas, commits y PRs. |
| **Google Stitch** | Fuente oficial de diseños UX/UI, consultada directamente por ChatGPT mediante Composio o por Antigravity mediante Stitch MCP (`Project ID: 14154800806258401003`). |
| **Usuario** | Define prioridades, autoriza tareas, transfiere prompts/resultados cuando sea necesario y aprueba explícitamente las fusiones. |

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
3. **Selección del ejecutor**: Se utiliza Antigravity (Flujo A) cuando está disponible y puede acceder al trabajo; de lo contrario, se activa el Flujo B (ChatGPT + Composio + Google AI Studio). La elección del ejecutor no cambia el alcance, las reglas Git ni los criterios de aceptación.
4. **Inicio (`status:in-progress`)**: El ejecutor seleccionado confirma el inicio en el Issue antes de modificar archivos. En el Flujo B, ChatGPT registra la preparación y el usuario confirma el inicio de implementación en AI Studio.
5. **Seguimiento**: El ejecutor informa avances y bloqueos (`status:blocked`). En el Flujo B, ChatGPT mantiene el registro de decisiones, prompts, entregas y pendientes de validación.
6. **Entrega (`status:in-review`)**: Los cambios se publican en una rama de tarea y se abre un Pull Request hacia `development`, enlazando el Issue. En el Flujo B, AI Studio no sustituye GitHub: el código generado debe transferirse a la rama y quedar disponible para inspección antes de considerar la entrega completa.
7. **Revisión**: ChatGPT revisa el diff y las evidencias, independientemente del ejecutor. Las correcciones se realizan en la misma rama.
7. **Aprobación e integración (`status:completed`)**: La fusión a `development` requiere obligatoriamente la aprobación explícita del usuario, independientemente del resultado de Codex Review. `status:completed` solo se aplica después de que el PR haya sido fusionado y el resultado haya sido verificado. `main` queda fuera del ciclo ordinario salvo autorización expresa.

### Etiquetas de estado oficiales

- `status:ready` — Tarea definida y autorizada para comenzar.
- `status:in-progress` — La tarea está siendo ejecutada por el flujo/agente seleccionado (Antigravity o AI Studio con coordinación de ChatGPT).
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

- **Limitación actual de Antigravity**: Su entorno puede no disponer de JDK ni Android SDK; no se declarará compilación local si no se ejecuta realmente.
- **Google AI Studio**: Es el entorno principal para implementar y compilar Android. Antigravity no tiene acceso directo ni control sobre su workspace; en el Flujo B, el usuario entrega el prompt preparado por ChatGPT y transfiere los cambios mediante Git.
- **Registro de evidencias**: Cuando la compilación o las pruebas se ejecuten en AI Studio u otro entorno externo, el resultado real (comando/acción, resultado, errores y, cuando sea posible, captura o log) debe quedar registrado en el Issue o PR correspondiente.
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

---

## 9. Flujos de ejecución alternativos (Antigravity opcional)

El proyecto dispone de dos flujos de ejecución equivalentes. Antigravity es un ejecutor opcional, no una dependencia obligatoria. Ambos flujos deben respetar las mismas ramas, Issues, criterios de aceptación, revisión y aprobación de integración.

### Flujo A — Antigravity

1. ChatGPT define el alcance, criterios de aceptación y restricciones en el Issue.
2. Antigravity inspecciona el estado de Git, conserva los cambios locales y trabaja en una rama aislada desde `origin/development`.
3. Antigravity consulta Stitch cuando la tarea requiere diseño y realiza la implementación.
4. Antigravity publica commits y abre un PR hacia `development`; ChatGPT revisa el diff y las evidencias.

### Flujo B — ChatGPT + Composio + Google AI Studio

1. ChatGPT inspecciona la rama `development`, los archivos relevantes, Issues y cambios existentes mediante la conexión autorizada de GitHub en Composio.
2. ChatGPT consulta directamente el proyecto Stitch mediante Composio (pantalla, HTML, capturas disponibles y sistema de diseño). Las referencias deben identificarse por sus IDs reales; no se inventan capturas ni medidas.
3. ChatGPT prepara un paquete de implementación para AI Studio: objetivo, contexto del código, archivos permitidos, comportamiento esperado, requisitos visuales, restricciones, criterios de aceptación y pruebas. El usuario copia el prompt en el workspace de AI Studio.
4. AI Studio implementa los cambios. El usuario sincroniza o exporta el resultado a una rama dedicada desde `origin/development`; nunca se incorporan cambios directamente a `main` ni se sobrescriben cambios locales desconocidos.
5. Antes de revisar, ChatGPT inspecciona el diff y confirma que la entrega incluye únicamente los archivos autorizados. Si el código solo existe en el workspace de AI Studio y no puede inspeccionarse, la tarea no está lista para revisión.
6. ChatGPT revisa arquitectura, compatibilidad, correspondencia con Stitch, posibles regresiones y criterios de aceptación. Se registran por separado revisión de código, compilación, pruebas y revisión de seguridad.
7. Se abre un PR hacia `development`. La fusión requiere aprobación explícita del usuario.

### Paquete de implementación para AI Studio

Cada tarea del Flujo B debe incluir, cuando corresponda:

- `PROMPT_IMPLEMENTACION.md`: instrucciones completas y acotadas para AI Studio.
- `REFERENCIA_STITCH.md`: proyecto/pantalla, IDs, HTML/capturas consultadas y especificaciones visuales verificadas.
- `CAMBIOS_REALIZADOS.md`: archivos modificados, componentes creados y decisiones técnicas.
- `VALIDACION.md`: compilación y pruebas ejecutadas, resultados, logs y pendientes.

Estos documentos son evidencia de coordinación; no sustituyen el código ni el diff del PR. Pueden mantenerse en el Issue/PR si no conviene añadir archivos al repositorio.

### Reglas comunes y límites de integración

- GitHub es la fuente de verdad; Stitch es la fuente de verdad del diseño; AI Studio es un entorno de implementación, no un repositorio alternativo.
- Composio solo puede operar sobre aplicaciones conectadas y autorizadas. Antes de ejecutar acciones se verifica el estado de conexión y se usan las herramientas/esquemas disponibles; no se presume que exista control programático de AI Studio.
- La entrega del prompt a AI Studio es manual mientras no exista y se verifique una integración compatible. ChatGPT no afirmará haber enviado prompts ni controlado el workspace si no lo hizo.
- Si Antigravity no responde, está bloqueado o no tiene acceso al entorno necesario, se activa el Flujo B sin duplicar trabajo ni descartar su estado local. Primero se comprueba si hay ramas/commits/PR existentes.
- Si el ejecutor alternativo no puede recuperar o publicar el código, se detiene la tarea y se documenta el bloqueo; no se reemplaza por copiar parches manualmente sin revisar el origen y el destino.
- Ningún flujo puede fusionar automáticamente. La aprobación explícita del usuario sigue siendo obligatoria.
