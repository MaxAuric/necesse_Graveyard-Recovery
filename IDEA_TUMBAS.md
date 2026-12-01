# Documento de Diseño: Graveyard Recovery (Necesse 1.4.0)

- **Nombre del mod:** Graveyard Recovery
- **Autor:** MaxAuric
- **Versión objetivo del juego:** Necesse `1.4.0`
- **Estado:** Refinamiento de diseño (previo a programación)

---

## 1. Concepto

**Graveyard Recovery** implementa un sistema de recuperación de objetos tras morir inspirado en **Valheim**, diseñado específicamente para **Necesse 1.4.0**, reutilizando recursos nativos del juego y evitando los errores comunes que sufren otras alternativas en la Workshop.

### Pilares del diseño
- **Estética 100% nativa:** Reutiliza el sprite de las tumbas/lápidas nativas de Necesse (sin sprites externos).
- **Recuperación ágil estilo Valheim (Click derecho):**
  - Si el jugador tiene **espacio libre suficiente**, al hacer **click derecho** sobre la tumba todos los objetos se transfieren automáticamente al inventario (sin abrir ventana) y el equipo (armadura, armas/hotbar, accesorios) se **auto-equipa** en sus ranuras correspondientes. La tumba desaparece al vaciarse.
  - Si **no hay espacio suficiente**, el click derecho **abre el inventario de la tumba** para recoger manualmente los ítems. Cuando queda vacía, la tumba desaparece sola.
- **Visibilidad y orientación:**
  - **Brillo en la oscuridad:** La tumba emite una luz tenue (aura/brillo fantasmal) para localizarla fácilmente de noche o en cuevas profundas.
  - **Marcador exacto en el mapa:** Registra un marcador en el mapa/minimapa en el punto exacto de la muerte (y lo elimina automáticamente al recuperar la tumba).
- **Robustez ante el entorno:** Inmune a estalactitas, ataques de jefes, explosiones y trampas que suelen destruir tumbas en otros mods.

### Puntos menores aún por confirmar antes de programar
- **¿Qué pasa si se golpea/pica la tumba?** Recomendación: hacerla **indestructible a golpes/pico** (solo recuperable con click derecho) para evitar roturas accidentales durante un combate; o bien permitir romperla solo si el dueño mantiene una acción explícita.
- **Etiqueta al pasar el cursor:** Mostrar nombre del dueño y cantidad de objetos (ej. *"Tumba de MaxAuric (24 ítems)"*).
- **Permisos en multijugador:** ¿Cualquier jugador puede abrir cualquier tumba, o solo el dueño (con opción configurable)?

---

## 2. Funcionamiento

### Flujo general
1. **Evento de muerte del jugador:**
   - El mod intercepta la muerte del jugador (`PlayerMob`) en el momento exacto en que el juego determina qué objetos deben soltarse según la penalización de muerte activa del mundo.
2. **Evaluación de penalización y contenido:**
   - Si según la penalización del mundo no se suelta ningún objeto (o el inventario aplicable está vacío), **no se crea ninguna tumba**.
3. **Captura con metadatos de ranura:**
   - En lugar de tirar `ItemPickupEntity` al suelo, el mod guarda cada `InventoryItem` junto con su **ranura/sección de origen** (armadura, cosméticos, trinkets, montura, hotbar, inventario principal) para poder restaurar todo en su sitio exacto.
4. **Creación de la tumba:**
   - Se genera la tumba en el lugar de la muerte (o posición segura más cercana si usamos objeto de mapa; ver sección 3).
   - Se añade el marcador en el mapa/minimapa y se activa su emisión de luz.
   - Todo se guarda mediante el sistema de persistencia de Necesse para sobrevivir reinicios del juego/servidor.
5. **Recuperación (Click derecho):**
   - El servidor comprueba si todos los objetos de la tumba caben en el jugador (considerando ranuras de equipo vacías + ranuras libres del inventario + apilado de stacks existentes).
   - **Caso A — Cabe todo:**
     1. Auto-equipa armadura, trinkets, montura y hotbar en sus ranuras originales **solo si están vacías**.
     2. Los ítems cuya ranura original esté ocupada por equipo temporal pasan al inventario principal.
     3. Restaura el resto de objetos al inventario.
     4. Elimina la tumba y su marcador del mapa, reproduciendo un sonido/efecto de confirmación.
   - **Caso B — No cabe todo:**
     1. Abre la interfaz de inventario de la tumba para que el jugador organice y saque ítems manualmente (también puede incluir botón de "Recoger todo lo posible").
     2. En cuanto la tumba queda completamente vacía, se cierra la interfaz, desaparece la tumba y se elimina el marcador del mapa.

### Análisis de las 5 opciones de penalización por muerte de Necesse

| # | Penalización de muerte | Comportamiento nativo de Necesse | Comportamiento en **Graveyard Recovery** |
|---|---|---|---|
| 1 | **Ninguna** (`NONE`) | El jugador conserva todos sus objetos al morir. | **No se genera tumba.** El mod no interviene. |
| 2 | **Soltar materiales** (`DROP_MATS`) | Solo se sueltan los ítems clasificados como materiales. El jugador conserva armas, armadura, herramientas y otros ítems. | **Se genera tumba** únicamente con los materiales perdidos (si hay al menos 1). Al hacer click derecho, se recogen automáticamente al inventario (no requiere re-equipar armadura/armas). |
| 3 | **Soltar inventario principal** (`DROP_MAIN_INVENTORY`) | Se suelta el inventario principal (conservando equipamiento/hotbar según las reglas del juego). | **Se genera tumba** con los ítems del inventario principal. Al hacer click derecho, si hay espacio libre, se devuelven automáticamente respetando sus ranuras originales (o espacios disponibles). |
| 4 | **Soltar todo el inventario** (`DROP_ALL`) | Se suelta todo: inventario principal, hotbar, armadura, trinkets, etc. | **Se genera tumba con todo lo perdido.** Al hacer click derecho, se activa el **auto-equipamiento completo estilo Valheim**: armadura, trinkets y hotbar vuelven a sus ranuras exactas (si están vacías) y el resto al inventario. |
| 5 | **Hardcore** (`HARDCORE`) | Muerte permanente del personaje (no reaparece normalmente). | **No se genera tumba** por defecto (o se deja que el juego maneje la muerte permanente sin bloquear ni crashear, contemplando también partidas multijugador Hardcore). |

> **Nota técnica clave:** Al engancharnos a la propia lógica de drop de Necesse (`DeathPenaltyEnum`), garantizamos respetar siempre las reglas exactas de la versión `1.4.0` (incluyendo ítems protegidos/bloqueados o cambios futuros del juego) sin duplicar ni borrar objetos por error.

---

## 3. Posibles errores y casos borde (Edge Cases)

### Errores reportados en otros mods de Necesse (prioridad alta)
- **Tumbas destruidas por estalactitas:**
  - En cuevas (nieve, pantano, cuevas profundas), las estalactitas que caen destruyen o reemplazan objetos del tile donde impactan.
  - *Prevención:* Si usamos una **Entidad (`LevelEntity` / `Mob` / entidad personalizada)** en lugar de un `GameObject` de tile, las estalactitas y bloques que caen no pueden sobrescribir ni destruir la tumba. Si usamos `GameObject`, habría que bloquear explícitamente el reemplazo/destrucción por daño ambiental. *(Por esto, **usar una Entidad personalizada que dibuje el sprite de la tumba** es una opción arquitectónica muy fuerte).*
- **Errores al morir contra jefes finales (Bosses / Arenas / Incursiones):**
  - Al morir contra jefes (proyectiles masivos, ataques que rompen bloques, arenas cerradas, cambios de fase o incursiones), otros mods fallan al buscar un tile libre o pierden la tumba al destruirse el bloque.
  - *Prevención:* Garantizar que el spawn de la tumba nunca lance excepciones por tile ocupado/inválido, hacerla inmune a daño de jefes/explosiones y asegurar un *fallback* seguro (nunca destruir los ítems si algo falla al crear la tumba).

### Otros casos borde críticos
- **Tile ocupado al morir (cofres, mesas, trampas, paredes):**
  - Nunca sobrescribir ni destruir un bloque/cofre del jugador al morir encima de él. Con una **Entidad** en la coordenada exacta `(x, y)` del jugador, este problema desaparece por completo.
- **Muerte en agua, lava o vacío:**
  - Si el jugador muere en bote sobre agua/lava, la tumba debe quedar accesible (ya sea flotando/interactuable desde un bote o buscando el borde sólido más cercano si es lava).
- **Auto-equipamiento cuando el jugador lleva equipo temporal:**
  - Si el jugador se equipó armadura o armas de respaldo para ir a buscar su tumba, **nunca sobrescribir ni borrar** el equipo actual. Regla segura: solo auto-equipar en ranuras vacías; el resto va al inventario libre (y si no cabe, abre la interfaz de la tumba).
- **Múltiples muertes seguidas:**
  - Morir de camino a recuperar una tumba debe crear una segunda tumba independiente sin borrar ni sobrescribir la primera, manteniendo ambos marcadores en el mapa.
- **Ítems complejos (bolsas/pouches, encantamientos, mejoras, durabilidad):**
  - Serializar cada `InventoryItem` usando el sistema nativo de `SaveData` / `GNDData` para no perder encantamientos, nivel de mejora ni el contenido de las bolsas (pouches/lunchbox/ammo pouch).
- **Duplicación de ítems (Duping) en multijugador:**
  - Toda la lógica de transferencia y borrado de la tumba debe ejecutarse **exclusivamente en el servidor** (`level.isServer()`), marcando la tumba como "en proceso de borrado" atómicamente para que dos jugadores no puedan clonar su contenido en el mismo tick.
- **Muerte dentro de Incursiones (Incursions) cerradas:**
  - Si el portal de la incursión se cierra, el nivel desaparece (comportamiento nativo del juego). Evaluar si dejarlo así o mostrar un aviso en chat al morir dentro de una incursión.
- **Persistencia al cerrar el juego o reiniciar servidor:**
  - La tumba, su lista de ítems con ranuras originales, el dueño y su marcador de mapa deben guardarse y recargarse correctamente en el mundo.

---

## 4. Cosas del juego a reutilizar

Para mantener el mod ligero, compatible con Necesse `1.4.0` y sin assets externos:

- **Sprite / Textura de tumba nativa:**
  - Reutilizar la textura de lápida/tumba ya incluida en `Necesse.jar` (`gravestone` / lápidas de cementerio).
- **Sistema de iluminación nativa:**
  - Motor de luces del nivel (`level.lightManager` / `GameLight`) para dar el brillo suave en la oscuridad sin crear shaders propios.
- **Sistema de inventario e interfaz nativa:**
  - `Inventory`, `InventoryItem`, `Container` y la ventana de contenedor estándar de Necesse (como la de los cofres) para cuando el jugador no tiene espacio suficiente y necesita abrir la tumba.
- **Lógica de muerte y penalizaciones (`DeathPenaltyEnum`):**
  - Parchear (`@ModMethodPatch`) el flujo de muerte/drop en `PlayerMob` para interceptar exactamente los objetos que el juego decide soltar según las 5 penalizaciones.
- **Persistencia (`SaveData` / `LoadData`):**
  - Guardado y carga nativos de Necesse para entidades/objetos y sus `InventoryItem` (conservando encantamientos y `GNDData`).
- **Marcador de mapa / minimapa:**
  - Sistema nativo de íconos/marcadores en mapa y minimapa de Necesse.
- **Sonidos y partículas nativas:**
  - Sonido de piedra/recogida y partículas nativas al aparecer y al vaciar/desaparecer la tumba.
