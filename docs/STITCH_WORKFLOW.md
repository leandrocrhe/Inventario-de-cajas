# Flujo de trabajo Google Stitch → Android

## Objetivo

Usar el proyecto privado de Google Stitch como fuente de referencia UX/UI y traducir sus diseños aprobados a componentes nativos Android mediante Kotlin y Jetpack Compose.

## Proyecto Stitch

- Nombre: Inventario de cajas
- Project ID: `14154800806258401003`
- Tipo: `DESIGN_V2`
- Visibilidad: `PRIVATE`
- Pantallas registradas en el inventario inicial: 45
- Catálogo: [SCREEN_CATALOG.md](../design/SCREEN_CATALOG.md)

## Herramientas y responsabilidades

- **ChatGPT:** coordina requisitos, análisis, especificaciones, revisión y criterios de aceptación.
- **Google Stitch:** fuente de diseño, pantallas, variantes y referencias visuales.
- **StitchMCP mediante Antigravity:** puente de acceso al proyecto Stitch. La conexión se verificó inicialmente con operaciones de lectura (`list_projects`, `get_project`, `list_screens`, `get_screen`).
- **Google AI Studio:** entorno de implementación asistida en el proyecto Android.
- **GitHub:** fuente de verdad del código y documentación, historial y revisión de cambios.
- **Entorno Android de pruebas:** compilación, ejecución y validación visual/funcional.

## Flujo por pantalla o componente

1. **Identificar:** localizar la pantalla en el catálogo por nombre e ID de Stitch.
2. **Inspeccionar:** recuperar con StitchMCP los detalles y el recurso HTML de la pantalla. No basarse solo en el título o los metadatos.
3. **Capturar:** obtener una captura visual verificable del diseño; los metadatos iniciales no incluían screenshot.
4. **Analizar:** extraer jerarquía, dimensiones, espaciado, tipografía, colores, componentes, estados e interacciones. Distinguir hechos observados de inferencias.
5. **Relacionar:** localizar los componentes Android existentes y las reglas de arquitectura antes de proponer cambios.
6. **Especificar:** preparar criterios de aceptación, estados, comportamiento, accesibilidad y alcance de archivos.
7. **Aprobar:** obtener aprobación del diseño y del alcance antes de cambios de diseño destructivos o implementación relevante.
8. **Implementar:** traducir el diseño a Jetpack Compose nativo; no incrustar HTML como sustituto de la UI Android.
9. **Validar:** comparar capturas con Stitch y ejecutar pruebas funcionales y de regresión.
10. **Registrar:** actualizar el catálogo y el changelog con referencias, estado, commit y observaciones.

## Reglas de seguridad y cambios

- La primera etapa de integración MCP se mantiene en modo lectura.
- No modificar, generar, renombrar ni eliminar diseños Stitch sin autorización explícita.
- No sobrescribir diseños existentes; crear variantes o propuestas separadas cuando corresponda.
- No guardar API keys, tokens ni secretos en el repositorio, prompts, documentación o capturas.
- Trabajar en la rama `development`; reservar `main` para versiones estables aprobadas.
- Antes de editar código, revisar el estado de la rama y los cambios existentes.
- Mantener los cambios acotados a la pantalla o componente solicitado.
- No actualizar el estado de una pantalla a «aprobada» o «implementada» sin evidencia.
- Tratar el HTML de Stitch como referencia de diseño y comportamiento, no como código Android listo para producción.

## Estados recomendados del catálogo

- `inventariada`: identificada en Stitch.
- `pendiente_inspeccion`: HTML/captura no examinados.
- `analizada`: estructura y comportamiento documentados.
- `propuesta`: existe una especificación de implementación.
- `aprobada`: el usuario aprobó la propuesta.
- `implementada`: existe implementación Android.
- `validada`: pruebas y comparación visual completadas.

## Próxima actividad

Inspeccionar los recursos HTML de las pantallas prioritarias, comenzando por «Administrar Zonas - Modo AMOLED» y «Administrar Zonas - Modo Oscuro Puro AMOLED». Comparar ambas con el componente Android existente antes de elegir una como referencia vigente.
