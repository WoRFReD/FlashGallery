# CONTEXTO_IA — FlashGallery
- **Propósito:** Galería Android rápida (Fotos/Vídeos, Recientes, APKs, Documentos) con visor multimedia, editor de fotos, escáner de documentos, OCR y OTA desde GitHub.
- **Versión actual:** `1.36` (`versionCode = 136`)
- **Stack:** Kotlin + Jetpack Compose (Material 3) + Coil + Media3 ExoPlayer + ML Kit OCR. SDK `min 26` / `target 34`.
- **Compilar / Publicar:** `actualizar_y_probar.bat` (o `gradlew.bat assembleRelease --no-daemon`, firma `flashchip-master.jks` V1+V2, ADB Wi-Fi automático, máx. 2 releases en GitHub, respaldo en `Z:\DIGIstorage\APPs_Atigravity\FlashGallery_APK`).

## Archivos clave
- `app/src/main/AndroidManifest.xml`: Permisos, `ACTION_VIEW` (fotos/vídeos/PDF/Office) y `PickerActivity` (`ACTION_GET_CONTENT`/`ACTION_PICK`).
- `app/src/main/java/com/flashchip/flashgallery/MainActivity.kt`: Navegación principal (4 pestañas: Fotos y Vídeos, Recientes, APKs, Documentos) y diálogos globales.
- `app/src/main/java/com/flashchip/flashgallery/PickerActivity.kt`: Modo Selector de archivos para adjuntar desde otras apps.
- `app/src/main/java/com/flashchip/flashgallery/viewmodel/MainViewModel.kt`: Estado global, selección múltiple/rango, mover archivos y OTA.
- `app/src/main/java/com/flashchip/flashgallery/ui/screens/PhotosScreen.kt`: Cuadrícula HD (480px ARGB_8888), rango por pulsación larga y vista previa rápida en selección.
- `app/src/main/java/com/flashchip/flashgallery/ui/screens/MediaViewerDialog.kt`: Visor fotos/vídeos, barra de tiempo 1:1, rotación vídeo sin recodificar y OCR.
- `app/src/main/java/com/flashchip/flashgallery/ui/screens/RecentsScreen.kt`: Radar universal de archivos nuevos + `AudioPlayerDialog.kt`.
- `app/src/main/java/com/flashchip/flashgallery/ui/components/PhotoEditorDialog.kt`: Editor con recorte libre/fijo (1:1, 16:9, A4...), escáner mágico + lupa 2.8x, anotaciones y pixelado.
- `app/src/main/java/com/flashchip/flashgallery/data/DocumentScannerHelper.kt`: Detección de folios (Otsu + componente conexo BFS) y enderezado proyectivo.
- `app/src/main/java/com/flashchip/flashgallery/ui/components/OfficeDocViewerDialog.kt`: Visor DOCX paginado estilo PDF con imágenes y tablas + Excel/PPT.
- `app/src/main/java/com/flashchip/flashgallery/ui/components/PdfViewerDialog.kt`: Visor PDF vertical continuo con desbloqueo de contraseña.

## Último cambio y estado
- Reglas maestras actualizadas: `.gitignore` ampliado (`*.apk`, `*.exe`, `*.aab` y temporales), `actualizar_y_probar.bat` con limpieza automática a 2 últimas releases en GitHub, y changelogs en lenguaje coloquial.
- **Pendiente:** Ninguno. Listo para nuevas peticiones del usuario.
