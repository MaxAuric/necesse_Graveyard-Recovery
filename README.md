# Graveyard Recovery (v1.0)

Mod para **Necesse 1.4.0** que añade un sistema de recuperación de objetos tras morir inspirado en **Valheim**, 100% basado en recursos nativos del juego.

## Características
- **Recuperación inteligente estilo Valheim (Click derecho):**
  - Si tienes espacio libre suficiente, recoge todos tus objetos al instante sin abrir ventanas y **auto-equipa** tu armadura, hotbar, trinkets y montura en sus ranuras originales (sin sobrescribir nunca equipo temporal).
  - Si no cabe todo, abre una interfaz estilo cofre colocada encima de tu inventario (con scroll automático para tumbas grandes, botón **Recoger todo** y manipulación libre de ítems). Al vaciarse, desaparece sola.
- **Respeto exacto de las 5 penalizaciones de muerte de Necesse:** `Ninguna`, `Soltar materiales`, `Soltar inventario principal`, `Soltar todo` y `Hardcore`.
- **Indestructible mientras tenga ítems:** Implementada como entidad protegida, inmune a pico, estalactitas, explosiones, trampas y ataques de jefes, sin sobrescribir cofres ni bloques.
- **Brillo en la oscuridad y flotación:** Emite un brillo suave de noche/cuevas; flota sobre agua y lava, y aparece sobre un **barquito de madera** estilo funeral vikingo si mueres en alta mar.
- **Marcador nativo `X` del mapa:** Recicla la `X` roja nativa y la elimina automáticamente al recuperar tu tumba o al cerrarse una incursión.
- **Tooltip detallado:** Muestra dueño, causa de muerte nativa del juego, hora de muerte del mundo, cantidad de ítems y permiso de acceso.
- **Menú de configuración in-game (`/grave`):**
  - Disponible para todos los jugadores sin necesidad de trucos.
  - 5 diseños nativos con vista previa en vivo: **Lápida 1**, **Lápida 2**, **Lápida de Cripta 1**, **Lápida de Cripta 2** y **Katana en Piedra**.
  - Opción para mostrar tu **casco equipado** sobre la tumba (en las 4 lápidas estándar).
  - Permisos configurables en **multijugador** (solo dueño vs. acceso libre).

## Documentación
- Diseño del mod: [`IDEA_TUMBAS.md`](IDEA_TUMBAS.md)
- Checklist de fases: [`PLAN_FASES.md`](PLAN_FASES.md)

## Compilación
```powershell
.\gradlew.bat buildModJar
```
El `.jar` generado aparece en `build/jar/GraveyardRecovery-1.4.0-1.0.jar`.
