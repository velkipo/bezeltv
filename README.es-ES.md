<p align="center">
  <img src="fastlane/metadata/android/en-US/images/tvBanner.png" alt="BezelTV" width="460" />
</p>

# BezelTV

[English](README.md) · [Español](README.es-ES.md)

**BezelTV** (`dev.velkipo.bezeltv`) es un launcher minimalista y ligero con estética Pure-Dark OLED desarrollado **100 % desde cero** en Kotlin y Jetpack Compose para TV + Material 3 Expressive UI, compatible con **Android TV, Google TV y Fire TV con Fire OS basado en Android** (`minSdk = 24`, `targetSdk = 35`).

- **Web oficial:** [bezeltv.app](https://bezeltv.app/)
- **Galería de arte y packs:** [bezeltv.app/gallery](https://bezeltv.app/gallery)
- **Compañero (`BezelTV Helper`):** [bezeltv.app/helper](https://bezeltv.app/helper)
- **Reportes y sugerencias:** [bezeltv.app/report](https://bezeltv.app/report)
- **Privacidad:** [bezeltv.app/privacy](https://bezeltv.app/privacy)
- **Licencia:** [GNU GPLv3](LICENSE) · [bezeltv.app/license](https://bezeltv.app/license) (`GPL-3.0-or-later`)
- **Estudio:** [velkipo_](https://velkipo.dev/) · `hello@velkipo.dev`

---

## Compatibilidad de Plataformas

- **Android TV y Google TV:** Android 7.0+ (`API 24+`).
- **Amazon Fire TV (solo Fire OS basado en Android):** Compatible únicamente con dispositivos Fire TV que ejecutan **Fire OS 6+ basado en Android**. **No compatible con Amazon Vega OS** (el nuevo sistema propio basado en Linux sin Android de Amazon).

---

## Principios Fundamentales

- **100 % Offline y sin permiso `INTERNET`:** BezelTV nunca declarará `android.permission.INTERNET` ni incorporará telemetría, analíticas, publicidad o SDKs propietarios ([Política de privacidad](https://bezeltv.app/privacy)).
- **Base de cero permisos:** Compilado con **0 `<uses-permission>`** en `AndroidManifest.xml`.
- **APK único + personalización local:** Los iconos (`1:1`) y banners (`16:9`) de las aplicaciones instaladas se leen directamente del sistema mediante `PackageManager`. Los iconos, fondos y packs `.zip` personalizados se importan de forma local (sin redistribuir marcas de terceros).

---

## Capturas

<details>
<summary>Ver capturas en TV (1080p)</summary>

| Inicio | Bóveda de aplicaciones |
|---|---|
| ![Inicio](fastlane/metadata/android/es-ES/images/tvScreenshots/1.png) | ![Bóveda](fastlane/metadata/android/es-ES/images/tvScreenshots/2.png) |
| **Entradas de TV** | **CustomArt y Packs** |
| ![Entradas](fastlane/metadata/android/es-ES/images/tvScreenshots/3.png) | ![CustomArt](fastlane/metadata/android/es-ES/images/tvScreenshots/4.png) |
| **Ajustes** | **Salvapantallas OLED / Carrusel** |
| ![Ajustes](fastlane/metadata/android/es-ES/images/tvScreenshots/5.png) | ![Salvapantallas](fastlane/metadata/android/es-ES/images/tvScreenshots/6.png) |

</details>

---

## Funcionalidades

- **Cuadrícula / Carrusel de Inicio (`16:9`):** Diseño configurable en **Cuadrícula** o **Carrusel** (**3 a 5 columnas** o `Automático`, por defecto `4` en Cuadrícula), escala al foco D-pad (`1.22×`), detección determinista de pulsación larga, foco inicial opcional en la primera app, menú contextual (`Mantener OK` / `Menú`) y reordenación libre mixta de aplicaciones y entradas de TV.
- **Barra Superior Minimalista:** Reloj en vivo (`Sistema` / `12 horas` / `24 horas`), indicador opcional opt-in de RAM/Disco y accesos directos por icono a **Aplicaciones** (por defecto), **Entradas TV**, **Bluetooth**, **Red** y **Ajustes de BezelTV** (mantén pulsado Ajustes para abrir el menú rápido: *Ajustes de BezelTV*, *Ajustes de BezelTV Helper* y *Ajustes del sistema*).
- **Bóveda de Aplicaciones:** Catálogo asíncrono vía `PackageManager` de `4 a 7` columnas (`Automático 4–6`), orden alfabético por nombre personalizado, filtros configurables (`Todas`, `En Inicio`, `No en Inicio`, `Ocultas`), fijado rápido en Inicio, personalización e **Información de la aplicación**.
- **Salvapantallas OLED antiquemado:** Reloj móvil tenue integrado sobre fondo `#000000` (desactivado por defecto, presets `1–30 min` o `Personalizado` `1–120 min`) y soporte estándar `DreamService` en Android TV / Google TV compatibles.
- **Entradas TV Estándar (`TvInputManager`):** Detección automática de entradas físicas (HDMI, sintonizadores TDT/analógico/cable/satélite, vídeo compuesto, componentes, euroconector/SCART, S-Video, audio/AUX, VGA, DVI, DisplayPort) filtrando duplicados virtuales/HDMI-CEC, reproducción nativa passthrough (`TvView`), apertura directa de TDT en Fire OS, tiles opcionales en Inicio y banners personalizados.
- **`CustomArt` Local y Packs `.zip`:**
  - Renombra u oculta aplicaciones y entradas de TV.
  - Importa iconos unificados `16:9` (normalizados a `960×540` en WebP Lossless en Android 11+ / PNG en Android 7–10; si subes un `1:1` te avisa y permite centrarlo sobre un lienzo `960×540` transparente) y fondos de pantalla (`centerCrop` a `1920×1080`, suavizado anti-banding en sombras + dither fino `1×1`, más oscurecimiento configurable `0% / 25% / 50% / 75%` para fondos personalizados).
  - Importa packs `.zip` locales (`icons/`, `wallpapers/`, `bezeltv-pack.json` opcional) — explora packs y fondos compatibles en la [Galería oficial](https://bezeltv.app/gallery).
- **Multiidioma y Diagnóstico Offline:** Inglés (`en`) por defecto y Español de España (`es-ES`) integrados con cambio de idioma en caliente (`API 24–35+`, preparado para Weblate), además de **Modo desarrollador (`.txt`)** opt-in (`4 MB` con rotación) y **Modo privacidad** para anonimizar datos personales.

---

### Formato estándar de Packs `.zip` e Importación Rápida

BezelTV admite packs `.zip` oficiales y comunitarios (disponibles también en [bezeltv.app/gallery](https://bezeltv.app/gallery)) con soporte opcional de importación rápida:

```text
mi-pack.zip
├── bezeltv-pack.json     # Opcional; activa la importación rápida con "preoptimized": true
├── icons/                # Iconos 16:9 (paquete.webp se auto-asigna; el resto va a Galería)
└── wallpapers/           # Fondos horizontales (mín. 1280×720, proporción 1.45–2.40, máx. 33 MB)
```

```json
{
  "format": "bezeltv-pack",
  "version": 1,
  "name": "Mi Pack OLED",
  "author": "Autoría",
  "preoptimized": true
}
```

- **Límites:** máximo `11 MB` por icono (`320×180` mín. en `16:9`, `192×192` mín. en `1:1`), `33 MB` por fondo (`1280×720` mín.), hasta `200` archivos / `500 MB` descomprimidos por `.zip`. Si un `.zip` solo trae imágenes sueltas en la raíz sin carpetas, la app pregunta si importarlas como iconos o como fondos.
- **Importación rápida (`"preoptimized": true` o `bezeltv:preoptimized="true"` en `XMP`/`EXIF` de WebP o `tEXt` de PNG):** los iconos sin pérdida (PNG / WebP Lossless `VP8L`) en `960×540` se copian tal cual sin recomprimir y los fondos limpios omiten el debanding lento.
- **Zona libre fija para diseñar fondos en Inicio (TV):** entre la barra superior (`y ≈ 161 px` en `1080p`) y la primera fila de tarjetas (`y ≈ 568 px` en reposo, `~540 px` con zoom `1.22×` al enfocar), la franja limpia garantizada va de **`y ≈ 180–540 px` (`1080p`)** / **`y ≈ 360–1080 px` (`4K`)** (~`17%–50%` de la altura total).

---

## Complemento Opcional: `BezelTV Helper`

Para mantener **BezelTV** estrictamente con **0 permisos**, las opciones de accesibilidad —remapeo de botones del mando, redirección de pantallas y sustitución de Inicio en Fire OS basado en Android— se ofrecen por separado en el complemento **BezelTV Helper** (`dev.velkipo.bezeltv.helper`). BezelTV lo detecta pasivamente mediante verificación `SHA-256` e integra su acceso automáticamente al instalarlo.

- **Web oficial y guía del Helper:** [bezeltv.app/helper](https://bezeltv.app/helper)
- **Repositorio y descargas en GitHub:** [github.com/velkipo/bezeltv-helper](https://github.com/velkipo/bezeltv-helper)

---

## Traducciones y Contribuciones

[![Estado de la traducción](https://hosted.weblate.org/widget/bezeltv/app/svg-badge.svg)](https://hosted.weblate.org/engage/bezeltv/)

- BezelTV utiliza `res/values/strings.xml` (`en`) como idioma base e incluye español de España (`res/values-es-rES/strings.xml`) (`generateLocaleConfig = true`).
- **Traduce en Hosted Weblate:** [hosted.weblate.org/projects/bezeltv](https://hosted.weblate.org/projects/bezeltv/) ([componente App](https://hosted.weblate.org/projects/bezeltv/app/))
- **Norma de traducción:** Al traducir, mantén una redacción neutra e inclusiva sin asumir el género de quien usa la aplicación.
- **Reportes y sugerencias:** Comparte incidencias, mejoras o registros de diagnóstico (con **Modo privacidad** si lo prefieres) en [bezeltv.app/report](https://bezeltv.app/report) o mediante Issues en GitHub.

---

## Compilación

```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

- La variante `release` aplica **R8** + reducción de recursos, omite `dependenciesInfo` para compilaciones reproducibles y lee la configuración de firma desde un `keystore.properties` local (excluido de Git).
- **Huella `SHA-256` del certificado oficial de firma:**
  ```text
  94:46:5B:7D:90:CA:E1:D4:5B:BB:FF:F8:59:0C:56:E6:BF:BE:73:5E:87:CB:EA:EA:A8:A5:5C:6C:6F:21:B0:8C
  ```
- **Verificar descargas de GitHub:** Cada release incluye su archivo de suma de verificación `.apk.sha256` (`sha256sum -c bezeltv-*.apk.sha256`).

---

## Android abierto y estándares europeos voluntarios

- **Keep Android Open:** Apoyamos [Keep Android Open](https://keepandroidopen.org/) — las personas deben conservar la libertad de instalar software de código abierto directamente en los dispositivos que poseen sin restricciones obligatorias.
- **Estándares europeos (alineación voluntaria FOSS):** Aunque como software libre no comercial esté exento, `velkipo_` alinea voluntariamente BezelTV con las prácticas de seguridad del **EU Cyber Resilience Act (CRA)**, accesibilidad **UNE-EN 301 549 / EAA** y distribución abierta (**DMA** + **F-Droid** *Reproducible Builds*).

---

## Enlaces

- [Web oficial](https://bezeltv.app/) · [Galería](https://bezeltv.app/gallery) · [Helper](https://bezeltv.app/helper) · [Privacidad](PRIVACY.md) · [Changelog](CHANGELOG.md) · [Reportes](https://bezeltv.app/report) · [Licencia](https://bezeltv.app/license)

---

*En caso de discrepancia entre traducciones, prevalece la versión en inglés (`README.md`).*
