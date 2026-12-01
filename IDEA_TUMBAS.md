# Documento de Diseño: Graveyard Recovery (Necesse 1.4.0)

- **Nombre del mod:** Graveyard Recovery
- **Autor:** MaxAuric
- **Versión objetivo del juego:** Necesse `1.4.0`
- **Estado:** Refinamiento de diseño (previo a programación)

---

## 1. Concepto

**Graveyard Recovery** implementa un sistema de recuperación de objetos tras morir inspirado en **Valheim**, diseñado específicamente para **Necesse 1.4.0**, reutilizando recursos nativos del juego y evitando los errores comunes que sufren otras alternativas en la Workshop.

### Pilares del diseño
- **Estética 100% nativa y personalizable:** Reutiliza los distintos diseños de tumbas/lápidas nativos de Necesse (sin sprites externos). Cada jugador podrá elegir su diseño preferido desde el menú de configuración del mod.
- **Recuperación ágil estilo Valheim (Click derecho):**
  - Si el jugador tiene **espacio libre suficiente**, al hacer **click derecho** sobre la tumba todos los objetos se transfieren automáticamente al inventario (sin abrir ventana) y el equipo (armadura, armas/hotbar, accesorios) se **auto-equipa** en sus ranuras correspondientes. La tumba desaparece al vaciarse.
  - Si **no hay espacio suficiente**, el click derecho **abre el inventario de la tumba** para recoger manualmente los ítems. Cuando queda vacía, la tumba desaparece sola.
- **Visibilidad y orientación:**
  - **Brillo en la oscuridad:** La tumba emite una luz tenue (aura/brillo fantasmal) para localizarla fácilmente de noche o en cuevas profundas.
  - **Marcador nativo en el mapa (`X`):** Se recicla completamente el sistema nativo de marcador de muerte de Necesse (la **`X`** en el mapa/minimapa), añadiendo la mejora de que **desaparece automáticamente** al recuperar/vaciar la tumba (o si su nivel deja de existir, como al cerrarse una incursión).
- **Información al pasar el cursor (Tooltip):**
  - **Nombre del dueño** de la tumba.
  - **Causa de la muerte:** reutiliza el texto nativo de muerte generado por el juego al fallecer el jugador.
  - **Hora de la muerte:** basada en la hora interna del mundo de Necesse.
- **Robustez ante el entorno (indestructible mientras tenga ítems):**
  - Funciona como un cofre protegido: **es completamente indestructible** (a pico, golpes, estalactitas, ataques de jefes, explosiones y trampas) **hasta que quede vacía**. En cuanto se vacía, desaparece automáticamente sin soltar un objeto decorativo.
- **Menú de configuración del jugador (Personalización y Multijugador):**
  - En el mismo menú/ajustes del mod, el jugador podrá configurar tanto **el diseño visual de su tumba** (entre las lápidas nativas del juego) como **los permisos en multijugador** (si permite o no que otros jugadores recojan las cosas de su tumba).

### Decisiones cerradas
- **Destructibilidad:** Indestructible mientras contenga objetos; desaparece automáticamente al vaciarse.
- **Tooltip:** Nombre del dueño + causa de muerte nativa + hora de muerte del juego.
- **Personalización y Multijugador:** Menú de ajustes con selector de diseño nativo de tumba + permisos multijugador (dueño exclusivo o acceso libre).
- **Mapa/Minimapa:** Reciclar la `X` de muerte nativa de Necesse y borrarla cuando se recupere la tumba o se cierre la incursión.
- **Incursiones:** Si se cierra la incursión sin recuperar la tumba, los objetos se pierden y la `X` desaparece (fomenta el cuidado del jugador).
- **Agua y lava (implementación definitiva):**
  - **Opción 1 (definitiva):** Tumba flotando sobre el agua/lava con balanceo suave, ligera inmersión sin base de tierra y brillo adaptado.
  - **Opción 3 (en alta mar del mundo base):** Tumba sobre un barquito de madera nativo (`woodBoat`, estilo funeral vikingo) al morir en mar abierto en la superficie.

### Ideas en papel para Fase 6 (NO programar hasta que se indique)
- **Casco del jugador sobre la tumba:** Dibujar el sprite del casco que llevaba equipado el jugador al morir posado encima de la lápida (detalle visual icónico con sprites nativos).
- **Más opciones de customización:** Expandir el menú `/grave` con nuevas opciones visuales y de personalización (por ejemplo, color del brillo de la tumba, más variantes o ajustes de comodidad).
- **Mejoras generales y lanzamiento (`v1.0`):** Pulido final de todo lo implementado, preparación del `.jar` definitivo, tag/release en GitHub y publicación en Steam Workshop.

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
   - Se guardan en la tumba los metadatos para el tooltip: **nombre del dueño**, **causa de la muerte** (texto nativo generado por el juego) y **hora de la muerte** (según el reloj interno del juego).
   - Se reutiliza el **marcador de muerte nativo (`X`)** en el mapa/minimapa y se activa su emisión de luz.
   - Todo se guarda mediante el sistema de persistencia de Necesse para sobrevivir reinicios del juego/servidor.
5. **Recuperación (Click derecho):**
   - Primero se verifican los **permisos de multijugador** configurados (dueño exclusivo o acceso libre).
   - El servidor comprueba si todos los objetos de la tumba caben en el jugador (considerando ranuras de equipo vacías + ranuras libres del inventario + apilado de stacks existentes).
   - **Caso A — Cabe todo:**
     1. Auto-equipa armadura, trinkets, montura y hotbar en sus ranuras originales **solo si están vacías**.
     2. Los ítems cuya ranura original esté ocupada por equipo temporal pasan al inventario principal.
     3. Restaura el resto de objetos al inventario.
     4. Elimina la tumba y quita la **`X`** del mapa, reproduciendo un sonido/efecto de confirmación.
   - **Caso B — No cabe todo:**
     1. Abre la interfaz de inventario de la tumba (estilo cofre) para que el jugador organice y saque ítems manualmente (también puede incluir botón de "Recoger todo lo posible").
     2. Mientras tenga objetos dentro, la tumba sigue siendo **indestructible**.
     3. En cuanto la tumba queda completamente vacía, se cierra la interfaz, desaparece la tumba y se elimina la **`X`** del mapa.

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
- **Muerte en agua o lava:**
  - *Plan principal (Opción 1):* La tumba queda flotando en el líquido en la posición exacta de la muerte, usando efectos nativos del juego (ligero balanceo + efecto/ondas de líquido) para simular flotación y permitir recuperarla al acercarse.
  - *En papel / Por confirmar (sin implementar todavía):* **Opción 3** (tumba sobre bote, solo al morir en mar, para el final del desarrollo) y **Opción 4** (borde sólido más cercano, solo como respaldo si la Opción 1 no queda bien).
- **Auto-equipamiento cuando el jugador lleva equipo temporal:**
  - Si el jugador se equipó armadura o armas de respaldo para ir a buscar su tumba, **nunca sobrescribir ni borrar** el equipo actual. Regla segura: solo auto-equipar en ranuras vacías; el resto va al inventario libre (y si no cabe, abre la interfaz de la tumba).
- **Múltiples muertes seguidas:**
  - Morir de camino a recuperar una tumba debe crear una segunda tumba independiente sin borrar ni sobrescribir la primera, manteniendo ambos marcadores en el mapa.
- **Ítems complejos (bolsas/pouches, encantamientos, mejoras, durabilidad):**
  - Serializar cada `InventoryItem` usando el sistema nativo de `SaveData` / `GNDData` para no perder encantamientos, nivel de mejora ni el contenido de las bolsas (pouches/lunchbox/ammo pouch).
- **Duplicación de ítems (Duping) en multijugador:**
  - Toda la lógica de transferencia y borrado de la tumba debe ejecutarse **exclusivamente en el servidor** (`level.isServer()`), marcando la tumba como "en proceso de borrado" atómicamente para que dos jugadores no puedan clonar su contenido en el mismo tick.
- **Muerte dentro de Incursiones (Incursions) cerradas:**
  - *Decisión:* Si el portal de la incursión se cierra antes de recuperar la tumba, **se pierden los objetos** (incentivando que el jugador sea cuidadoso) y la **marca `X` del mapa desaparece automáticamente** para no dejar marcadores huérfanos de un nivel que ya no existe.
- **Sincronización del marcador `X` nativo con múltiples muertes:**
  - Verificar cómo maneja Necesse `1.4.0` las marcas `X` cuando el jugador muere varias veces seguidas (si el juego solo guarda la última `X` o una lista de muertes) para que al recoger una tumba solo se borre la `X` correspondiente.
- **Persistencia al cerrar el juego o reiniciar servidor:**
  - La tumba, su lista de ítems con ranuras originales, el dueño, la causa y hora de muerte, y su marcador `X` deben guardarse y recargarse correctamente en el mundo.

---

## 4. Cosas del juego a reutilizar

Para mantener el mod ligero, compatible con Necesse `1.4.0` y sin assets externos:

- **Sprites / Texturas de tumbas nativas (customizables):**
  - Reutilizar los distintos diseños de lápidas/tumbas ya incluidos en `Necesse.jar` (`gravestone` / lápidas de cementerio) para que el jugador pueda elegir su diseño favorito desde los ajustes.
  - *(Por confirmar para fase final en mar: sprite nativo de bote para Opción 3).*
- **Sistema de iluminación nativa:**
  - Motor de luces del nivel (`level.lightManager` / `GameLight`) para dar el brillo suave en la oscuridad sin crear shaders propios.
- **Sistema de inventario e interfaz nativa:**
  - `Inventory`, `InventoryItem`, `Container` y la ventana de contenedor estándar de Necesse (como la de los cofres) para cuando el jugador no tiene espacio suficiente y necesita abrir la tumba.
- **Lógica de muerte y penalizaciones (`DeathPenaltyEnum`):**
  - Parchear (`@ModMethodPatch`) el flujo de muerte/drop en `PlayerMob` para interceptar exactamente los objetos que el juego decide soltar según las 5 penalizaciones.
- **Persistencia (`SaveData` / `LoadData`):**
  - Guardado y carga nativos de Necesse para entidades/objetos y sus `InventoryItem` (conservando encantamientos y `GNDData`).
- **Marcador de muerte nativo (`X`) en mapa y minimapa:**
  - Reciclar íntegramente el sistema de marca `X` que Necesse ya coloca al morir (sin crear íconos nuevos), extendiéndolo únicamente para **eliminar la `X` al vaciar/quitar la tumba** o al cerrarse una incursión.
- **Texto nativo de causa de muerte y reloj del juego:**
  - Reutilizar el mensaje localizado de muerte (`GameMessage`) que genera Necesse al fallecer el jugador y la hora actual del mundo (`WorldEntity`) para mostrar ambos en el tooltip de la tumba.
- **Sonidos y partículas nativas:**
  - Sonido de piedra/recogida y partículas nativas al aparecer y al vaciar/desaparecer la tumba.
