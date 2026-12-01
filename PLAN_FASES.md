# Plan de Implementación — Graveyard Recovery (Necesse 1.4.0)

Checklist vivo de desarrollo por fases. Al completar cada fase se compila, se prueba in-game con `runDevClient` y se hace commit a GitHub.

---

## Fase 1 — Proyecto base Gradle en Necesse `1.4.0`
- [x] Crear estructura Gradle (`gradlew`, `settings.gradle`, `build.gradle`) en `Graveyard-Recovery/` apuntando a Necesse `1.4.0`.
- [x] Configurar metadatos del mod (`maxauric.graveyardrecovery`, `Graveyard Recovery`, autor `MaxAuric`, `clientside = false`).
- [x] Crear clase principal `@ModEntry` (`GraveyardRecoveryMod`) con log de arranque.
- [x] Verificar compilación exitosa con `.\gradlew.bat buildModJar`.
- [x] **Prueba in-game:** Abrir Necesse con Steam abierto y confirmar que **Graveyard Recovery** aparece activo en el menú **Mods** sin errores.

---

## Fase 2 — Entidad Tumba + Captura de muerte (5 penalizaciones) + Brillo y Persistencia
- [x] Inspeccionar `PlayerMob`, `GameDeathPenalty` y `GravestoneObject` en `Necesse.jar` (`1.4.0`).
- [x] Crear la entidad de tumba indestructible (inmune a pico, estalactitas, jefes y explosiones) con sprite nativo y luz tenue en la oscuridad.
- [x] Interceptar el evento de muerte respetando exactamente las 5 opciones de `GameDeathPenalty` (`NONE`, `DROP_MATS`, `DROP_MAIN_INVENTORY`, `DROP_FULL_INVENTORY`, `HARDCORE`).
- [x] Guardar ítems junto con sus ranuras originales, dueño, causa de muerte nativa (`GameMessage`) y hora de muerte del juego.
- [x] Implementar persistencia (`addSaveData` / `applyLoadData`) para sobrevivir reinicios del mundo/servidor.
- [x] **Prueba in-game:** Usar `/deathpenalty` y `/die`; verificar spawn de tumba, brillo nocturno, indestructibilidad y persistencia tras guardar y salir.

---

## Fase 3 — Recuperación estilo Valheim + Interfaz + Tooltip
- [x] Implementar click derecho inteligente:
  - [x] Si hay espacio suficiente: transferir todo automáticamente, **auto-equipar** armadura/hotbar/trinkets en ranuras vacías (sin sobrescribir equipo temporal) y eliminar la tumba.
  - [x] Si no hay espacio suficiente: abrir la interfaz de inventario de la tumba (estilo cofre) y eliminar la tumba automáticamente al quedar vacía.
- [x] Implementar tooltip al pasar el cursor: dueño + causa de muerte nativa + hora de muerte del juego.
- [x] Protección anti-duplicación (ejecución atómica en servidor) + ajuste visual de la base del sprite de la tumba (`rotation = 0`).
- [x] **Prueba in-game:** Probar recuperación con inventario vacío, inventario lleno y llevando equipo temporal puesto.

---

## Fase 4 — Marcador nativo `X` del mapa + Incursiones + Flotación (Opción 1)
- [x] Integrar borrado automático de la **`X` nativa** del mapa/minimapa al vaciar la tumba (`PacketClearGraveDeathMarker` + `ServerClient.removeDeathLocation`).
- [x] Manejar múltiples muertes seguidas sin borrar marcadores de otras tumbas activas.
- [x] Limpiar la **`X` nativa** si la tumba estaba en una incursión que se cerró (`IncursionDeleteLevelPatch`).
- [x] Implementar **Opción 1** para agua y lava (tumba flotando con balanceo suave, ligera inmersión sin base de tierra y brillo adaptado a agua/lava).
- [ ] **Prueba in-game:** Verificar desaparición de `X`, muertes múltiples, muerte en agua/lava y cierre de incursión.

---

## Fase 5 — Configuración (Diseños nativos + Permisos multijugador) y Pulido final
- [ ] Menú/configuración del jugador para elegir el diseño visual de tumba entre las lápidas nativas del juego.
- [ ] Opción configurable de permisos en multijugador (solo dueño vs. acceso libre).
- [ ] Pruebas de multijugador (`runServer` + `runClient`).
- [ ] *(Por confirmar)* Evaluar activar **Opción 3** (tumba sobre bote al morir en mar).
- [ ] Preparar `.jar` final (`1.0`) y guía de subida a Steam Workshop.
