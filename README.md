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

## Instalación
### Opción 1: Steam Workshop (Recomendada)
1. Suscríbete a **Graveyard Recovery** en la Steam Workshop de Necesse.
2. Abre el juego, entra al menú **Mods** y asegúrate de que esté activado.

### Opción 2: Instalación manual (`.jar`)
1. Descarga `GraveyardRecovery-1.4.0-1.0.jar` desde la sección **Releases** de este repositorio.
2. Copia el archivo `.jar` dentro de la carpeta de mods de Necesse según tu sistema operativo:
   - **Windows:** `%APPDATA%\Necesse\mods\` *(es decir, `C:\Users\<TuUsuario>\AppData\Roaming\Necesse\mods\`)*
   - **macOS:** `~/Library/Application Support/Necesse/mods/`
   - **Linux:** `~/.config/Necesse/mods/`
3. Si la carpeta `mods` no existe, créala manualmente.
4. Abre **Necesse**, entra al menú **Mods**, verifica que **Graveyard Recovery** esté marcado y guarda los cambios.

> **Multijugador:** Como el mod registra entidades, contenedores y sincronización propia, debe estar instalado tanto en el **servidor/host** como en todos los **clientes** que se conecten.

## Compilación (solo para desarrolladores)
> **¿Solo quieres jugar con el mod?** No necesitas hacer nada de esta sección; sigue directamente los pasos de **Instalación** arriba.

Esta sección es únicamente para quienes quieran clonar o hacer un *fork* del repositorio para modificar el código, probar cambios, corregir algún error o actualizar el mod a una versión futura del juego.

### Requisitos
- **Java Development Kit (JDK 17)** instalado (por ejemplo, Eclipse Temurin 17).
- **Necesse `1.4.0`** instalado en Steam (Gradle detecta automáticamente `Necesse.jar` en la ruta estándar de Steam; si lo tienes en otro disco, ajusta `gameDirectory` en `build.gradle`).

### Comandos
- **Generar el `.jar` del mod:**
  ```powershell
  .\gradlew.bat buildModJar
  ```
  El archivo compilado se generará en `build/jar/GraveyardRecovery-1.4.0-1.0.jar`.

- **Probar el mod en modo desarrollo:**
  ```powershell
  .\gradlew.bat runDevClient
  ```
## Compilación
```powershell
.\gradlew.bat buildModJar
```
El `.jar` generado aparece en `build/jar/GraveyardRecovery-1.4.0-1.0.jar`.
