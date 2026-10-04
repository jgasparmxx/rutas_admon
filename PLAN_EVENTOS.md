# Plan: Convocatorias para Eventos y Alta Rápida de Usuarios

Este plan detalla cómo implementar eventos sin depender de rutas fijas, manteniendo la base de datos casi intacta.

## Fase 1: Adaptación de Datos y Convenciones (Sin tocar la Tabla)
1. **El truco del ID `#E`**: 
   Al guardar un evento, el campo `id_ruta` (o su equivalente) se llenará con un identificador único que inicie con `#E` (ej. `#E-Posada2026`). Esto permite identificar eventos en el código haciendo `rutaId.startsWith("#E")`.
2. **Campos Libres (Comida, Equipo, Ropa)**: 
   Utilizaremos un campo de texto existente en la convocatoria (ej. `descripcion`, `observaciones`). En la UI se pedirán por separado, pero al guardar se concatenarán en este único campo.
   *(Ej: "Comida: [txt] \nEquipo: [txt] \nRopa: [txt]")*

## Fase 2: UI - Creación del Evento
1. **Nueva Tarjeta de Creación**:
   * Mantener la tarjeta actual de "Crear Convocatoria a Ruta".
   * Crear una nueva tarjeta o pestaña: "Crear Evento".
   * El "Tipo de Ruta" será "Evento" por omisión (editable).
   * En lugar de buscador de rutas, un campo para "Nombre del Evento" (genera el código `#E`).
   * 3 campos de texto libre para: Comida, Equipo, Vestimenta.

## Fase 3: Proceso de "Alta Rápida" (Invitados sin App)
1. **UI de Alta Rápida**:
   * En la gestión de la convocatoria, botón: **"Invitar persona sin App"**.
   * Abre un Dialog pidiendo solo: **Nombre, Teléfono, Email**.
2. **Registro**:
   * Insertar usuario en BD con estado "Incompleto".
   * Inscribirlo a la convocatoria actual.
3. **Envío de Enlace**:
   * Generar texto pre-armado y abrir intent (WhatsApp/SMS).
   * *(Ej: "¡Hola! Te invité a [Evento]. Descarga la app aquí [Link] y entra con tu correo para completar tus datos.")*

## Fase 4: Ajustes en el Feed / Listado
1. **Renderizado Condicional**:
   * Al mostrar la lista: `val esEvento = convocatoria.rutaId.startsWith("#E")`
   * Si es evento: Cambiar el ícono a algo festivo (🎉) y ocultar botones exclusivos de rutas (mapa, elevación).
