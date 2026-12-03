# Plan de Trabajo — Graveyard Recovery `v1.1` (Pendientes)

> **Estado:** En papel / Backlog futuro (sin programar todavía).

Hoja de ruta organizada por fases para la actualización **`v1.1`** de **Graveyard Recovery**, enfocada en soporte multi-idioma, prevención de exploits y corrección de errores reportados por la comunidad.

---

## Fase 1 — Localización multi-idioma (ES, EN, RU, ZH-CN)
Migrar todos los textos visibles del mod al sistema nativo de idiomas de Necesse (`Localization` / `LocalMessage`) para que cada jugador vea el mod en el idioma configurado en su juego (incluso en el mismo servidor multijugador).

- [ ] Reemplazar todos los textos fijos en Java por claves de localización (`graveyardrecovery.*`):
  - [ ] Tooltip y nombre de la tumba (`GraveMob`: dueño, objetos guardados, acceso libre/privado, mensajes de permiso denegado, texto de interacción).
  - [ ] Interfaz de inventario de la tumba (`GraveContainerForm`: botón *Recoger todo*).
  - [ ] Menú de configuración `/grave` (`GraveSettingsContainerForm` y `GraveSettingsCommand`: título, etiquetas de los 5 diseños, checkboxes, botón cerrar).
- [ ] Crear archivos de traducción en `src/main/resources/locale/`:
  - [ ] `en.lang` — Inglés (idioma base / fallback de Necesse).
  - [ ] `es.lang` — Español.
  - [ ] `ru.lang` — Ruso.
  - [ ] `zh-cn.lang` — Chino Simplificado.
- [ ] **Prueba in-game:** Cambiar el idioma de Necesse entre Español, Inglés, Ruso y Chino Simplificado y verificar que todos los textos, tooltips y botones encajan bien sin salirse de los bordes.

---

## Fase 2 — Prevención de exploit: Temporizador de desaparición tras lootear
Actualmente, como el jugador puede manipular y dejar objetos dentro de la tumba, existe el **exploit** de usar una tumba indestructible como si fuera un cofre permanente gratuito.

### Mecánica propuesta
- Mientras la tumba **no haya sido looteada/tocada**, permanece intacta esperando al jugador (sin límite de tiempo).
- Una vez que la tumba es **looteada** y **todavía quedan objetos dentro**, se activa un **temporizador de 30 minutos** para terminar de recoger lo restante.
- El **tiempo restante de desaparición** se muestra directamente en el **tooltip** de la tumba (por ejemplo: *Desaparece en: 29:45*).
- Si el jugador vacía la tumba antes de los 30 minutos, desaparece normalmente como hasta ahora. Si el temporizador llega a `00:00`, la tumba desaparece y se limpia su marca `X` del mapa.

### Checklist
- [ ] Añadir estado de temporizador en `GraveMob` (`lootedOnce`, `despawnTimeRemaining` = 30 minutos).
- [ ] Activar el temporizador cuando se saque/manipule contenido de la tumba y aún queden ítems dentro (incluyendo recogida parcial con *Recoger todo*).
- [ ] Sincronizar el temporizador servidor → cliente y mostrar la línea de **tiempo restante** en el tooltip de la tumba (localizada en los 4 idiomas).
- [ ] Persistir el temporizador en disco (`addSaveData` / `applyLoadData`) para que no se reinicie al cerrar y abrir el mundo/servidor.
- [ ] Al agotarse el tiempo, eliminar la tumba y limpiar su marcador `X` nativo del mapa.
- [ ] **Prueba in-game:** Verificar activación del temporizador, visualización en el tooltip, persistencia tras reiniciar mundo y desaparición + limpieza de `X` al llegar a cero.

---

## Fase 3 — Corrección de errores reportados por la comunidad
Espacio reservado para recopilar y resolver cualquier bug o caso borde reportado por jugadores en Steam Workshop o GitHub Issues tras el lanzamiento de la `v1.0`.

### Lista de reportes pendientes
- [ ] *(Sin reportes todavía — ir anotando aquí los bugs que reporten los usuarios).*

---

## Fase 4 — Empaquetado y lanzamiento de `v1.1`
- [ ] Actualizar versión a `1.1` en `build.gradle` y actualizar `README.md`.
- [ ] Compilar `GraveyardRecovery-1.4.0-1.1.jar` con `.\gradlew.bat clean buildModJar`.
- [ ] Crear tag `v1.1` y publicar el Release en GitHub con el `.jar` adjunto.
- [ ] Actualizar el artículo existente en **Steam Workshop** usando `.\gradlew.bat runClient` → **Mods** → **Subir a Steam Workshop** (seleccionando el mod ya publicado para actualizarlo en lugar de crear uno nuevo).
- [ ] Actualizar la descripción en Steam Workshop quitando la nota de "solo español" y anunciando los nuevos idiomas + cambios de la `v1.1`.
