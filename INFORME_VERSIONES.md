# 📋 HISTORIAL Y CONTROL DE VERSIONES
> **Proyecto:** FlashGallery  
> **Autor:** WoRFReD • **Canal:** FlashChip (https://youtube.com/@flashchiped)  
> **Versión Actual:** 1.36 • **Código:** 136 • **Fecha de Inicio:** 14/10/2026  
> **Ubicación:** C:\APPs_Atigravity\FlashGallery_APK  

---

## 📌 Guía de Clasificación de Cambios
Cada nueva versión debe documentar sus modificaciones usando estos identificadores:
* 🟢 **[NUEVA_FUNCION]**: Incorporación de nuevas pantallas, herramientas o capacidades.
* 🟡 **[INTERFAZ]**: Cambios visuales, temas, colores, animaciones, tipografías o layouts.
* 🔴 **[CORRECCION]**: Solución de bugs, crashes, cierres inesperados o fallos de compilación.
* 🔵 **[OPTIMIZACION]**: Reducción de tiempos de carga, memoria, peso de APK o rendimiento.
* 🟣 **[SEGURIDAD]**: Permisos de Android, firmas, certificados o compatibilidad.

---

## 🚀 Versión 1.36 (Código: 136) — 29/12/2026
### *Detección inteligente de folios por componente conexo y Lupa de precisión (2.8×) en esquina contraria*

* 🔵 **[OPTIMIZACION]**: Reescritura del algoritmo de auto-detección de folios/tickets (`DocumentScannerHelper`): ahora combina umbral adaptativo de **Otsu + filtro de baja saturación de papel + relleno de huecos internos (texto/dibujos) + erosión/dilatación morfológica + componente conexo principal centrado (BFS)** para ignorar reflejos, rotuladores, mesas o baldosas del fondo y clavar el documento real.
* 🟢 **[NUEVA_FUNCION]**: **Lupa de precisión 2.8× en la esquina contraria**: al pulsar y arrastrar cualquiera de las 4 esquinas (tanto en *Escáner* como en *Recorte Libre*), aparece automáticamente una lupa circular Cyberpunk con mira telescópica en la **esquina contraria** de la pantalla para ver al milímetro dónde estás colocando la esquina sin que te tape el dedo.

---

## 🚀 Versión 1.35 (Código: 135) — 29/12/2026
### *Recorte con marco fijo y movimiento/zoom de imagen en proporciones 1:1, 16:9, 4:3 y A4*

* 🟡 **[INTERFAZ]**: Mejora de ergonomía en el editor de recorte:
  * En modo **Libre**: la imagen permanece fija y arrastras las 4 esquinas o desplazas el recuadro libremente.
  * En proporciones fijas (**`1:1`**, **`4:3`**, **`3:4`**, **`16:9`**, **`9:16`**, **`A4`**): el **recuadro queda fijo y centrado** mientras mueves con 1 dedo y haces **pinch-to-zoom (1x–5x)** directamente sobre la **imagen** por detrás, con interior a todo color y exterior grisáceo oscurecido, impidiendo que queden huecos negros.

---

## 🚀 Versión 1.34 (Código: 134) — 29/12/2026
### *Recorte interactivo con proporciones (1:1, 16:9, 4:3, A4) y Escáner Mágico de Documentos*

* 🟢 **[NUEVA_FUNCION]**: Herramienta de **Recorte Interactivo (`EditorTab.CROP`)** en el editor de fotos: marco con 4 esquinas arrastrables en L, desplazamiento del recuadro, gesto de pellizco con dos dedos (pinch-to-zoom) y proporciones rápidas (`Libre`, `1:1`, `4:3`, `3:4`, `16:9`, `9:16`, `A4`).
* 🟡 **[INTERFAZ]**: Vista previa de contraste inteligente en recorte y escáner: lo que queda **dentro** del recuadro/documento se muestra a **todo color** (con rejilla de regla de tercios), mientras que todo lo que queda **fuera** se muestra en **grisáceo oscurecido**.
* 🟢 **[NUEVA_FUNCION]**: **Escáner Mágico de Documentos (`EditorTab.SCANNER` + `DocumentScannerHelper`)**: detección automática de bordes de folios A4, facturas o carteles, 4 esquinas independientes arrastrables y transformación proyectiva exacta (`Matrix.setPolyToPoly`) para enderezar perspectiva al instante (en color original o con filtro Escáner B/N de alto contraste).
* 🔵 **[OPTIMIZACION]**: Historial de deshacer multinivel (`bitmapUndoStack`): el botón **Deshacer** ahora también revierte recortes y escaneos completos además de trazos de anotación.

---

## 🚀 Versión 1.33 (Código: 133) — 29/12/2026
### *Vista previa rápida en modo selección sin perder las fotos marcadas*

* 🟢 **[NUEVA_FUNCION]**: Botón de vista previa rápida en modo selección (esquina inferior izquierda de cada miniatura con icono de 4 flechas `ZoomOutMap` en `FlashCyan`): permite abrir cualquier foto o vídeo a pantalla completa mientras estás seleccionando un lote, comprobar si quieres borrarlo o conservarlo y volver con el botón Atrás del móvil **sin deseleccionar ninguna de las fotos ya marcadas**.
* 🟡 **[INTERFAZ]**: Botón circular flotante semi-transparente con borde neón `FlashCyan`, compatible tanto en la vista de Línea de tiempo como dentro de las carpetas de apps.

---

## 🚀 Versión 1.32 (Código: 132) — 29/12/2026
### *Miniaturas HD nítidas (480px en ARGB_8888) sin perder fluidez*

* 🟡 **[INTERFAZ]**: Mejora notable de nitidez en miniaturas de la galería: resolución adaptativa a **480×480 px** en vista de 3 columnas (y 256×256 px en 5 columnas), portadas de carpetas a **512 px** y miniaturas de Recientes a **224 px**.
* 🟡 **[INTERFAZ]**: Color completo de 32 bits (`ARGB_8888`, desactivando `RGB_565`) eliminando el grano y los cortes de color en capturas de pantalla y degradados.
* 🔵 **[OPTIMIZACION]**: Filtro inteligente en `MediaStoreThumbnailFetcher`: si Android devuelve un mini-thumbnail EXIF borroso (como 160×120 px) al pedir 480 px, delega automáticamente a Coil para decodificar y cachear en disco una miniatura nítida real.

---

## 🚀 Versión 1.31 (Código: 131) — 28/12/2026
### *Modo Selector de Archivos (ACTION_GET_CONTENT / ACTION_PICK) para subir fotos y archivos desde cualquier app*

* 🟢 **[NUEVA_FUNCION]**: Nueva `PickerActivity` dedicada al Modo Selector de Android (`ACTION_GET_CONTENT` y `ACTION_PICK` con soporte `CATEGORY_OPENABLE` para `*/*`, `image/*` y `video/*`): permite que **FlashGallery** aparezca directamente como opción al adjuntar o subir fotos, vídeos, audios y documentos desde Antigravity, Chrome, WhatsApp, Telegram y cualquier otra aplicación.
* 🟢 **[NUEVA_FUNCION]**: Soporte para selección simple (1 toque envía al instante) y selección múltiple (`EXTRA_ALLOW_MULTIPLE` con devolución segura de `ClipData` y `FLAG_GRANT_READ_URI_PERMISSION`), incluyendo pestañas de **Fotos y Vídeos**, **Recientes** y **Documentos** con selección por rango.
* 🟣 **[SEGURIDAD]**: Actividad independiente sin `singleTask` para garantizar la entrega fiable de resultados (`RESULT_OK`) y conversión automática de rutas a URIs seguros de `FileProvider` / `MediaStore`.

---

## 🚀 Versión 1.30 (Código: 130) — 27/12/2026
### *Visor DOCX paginado estilo PDF: hojas blancas, imágenes embebidas, tablas ricas y zoom*

* 🟢 **[NUEVA_FUNCION]**: Extracción y renderizado de imágenes embebidas en archivos DOCX (`word/_rels/document.xml.rels` + `word/media/*`): muestra todas las fotos, diagramas y esquemas técnicos exactamente en su posición original, tanto dentro de párrafos como dentro de celdas de tablas.
* 🟢 **[NUEVA_FUNCION]**: Visor DOCX paginado estilo PDF: hojas blancas A4 con paginación real (respetando saltos de página `<w:br w:type="page"/>`, `<w:lastRenderedPageBreak/>`, `<w:pageBreakBefore/>` y `<w:sectPr>`, con auto-paginación A4 inteligente si no existen), numeración de página y pastilla flotante Cyberpunk con salto rápido por deslizador y botones de zoom (`-` / `+`).
* 🟢 **[NUEVA_FUNCION]**: Lightbox con pinch-to-zoom para imágenes del DOCX: toca cualquier foto o diagrama dentro del documento para ampliarlo a pantalla completa hasta 5x.
* 🟡 **[INTERFAZ]**: Soporte de estilos de texto enriquecido (negrita, cursiva, subrayado, colores, tamaños de fuente y alineación) y tablas estilo Word con bordes definidos y sombreado de cabeceras.

---

## 🚀 Versión 1.29 (Código: 129) — 16/12/2026
### *Corrección de precisión y seguimiento 1:1 en la barra de tiempo de vídeos*

* 🔴 **[CORRECCION]**: Sustitución del `Slider` estándar por una barra de tiempo táctil personalizada (`Canvas` + `awaitEachGesture`) que sigue el dedo 1:1 sin cortes y actualiza el fotograma del vídeo en vivo mientras arrastras.
* 🔴 **[CORRECCION]**: Eliminación definitiva del conflicto con el scroll lateral (`HorizontalPager`): área táctil ampliada a `44.dp` de altura y escudo táctil en toda la barra inferior para que tocar o arrastrar cerca de la barra jamás pase accidentalmente al siguiente vídeo o foto.
* 🟡 **[INTERFAZ]**: Feedback visual Cyberpunk al arrastrar: el punto y la pista se amplían suavemente con un halo neón `FlashCyan` mientras ajustas el segundo exacto.

---

## 🚀 Versión 1.28 (Código: 128) — 16/12/2026
### *Barra de progreso en vídeos, pestaña universal "Recientes" y mover a carpeta en APKs/Documentos*

* 🟢 **[NUEVA_FUNCION]**: Barra de progreso interactiva (Seekbar Cyberpunk) en el reproductor de vídeo: permite desplazarse libremente en el tiempo con contador actual y duración total (`00:00 / 01:45`), botón Play/Pause sincronizado y bloqueo automático del swipe lateral mientras se arrastra el deslizador.
* 🟢 **[NUEVA_FUNCION]**: Nueva pestaña "Recientes" (Radar universal de archivos nuevos): detecta y muestra al instante todo lo nuevo que entra al móvil (fotos, vídeos, notas de voz y audios de WhatsApp/Telegram, PDFs, Office, APKs, ZIPs y descargas), indicando la carpeta de origen, tiempo relativo y filtros rápidos por tipo.
* 🟢 **[NUEVA_FUNCION]**: Reproductor nativo de Audios (`AudioPlayerDialog`): reproduce notas de voz de WhatsApp (`.opus`, `.ogg`, `.m4a`, `.mp3`, `.wav`) directamente dentro de FlashGallery con barra de tiempo, botón de mover y compartir.
* 🟢 **[NUEVA_FUNCION]**: Mover a carpeta universal (APKs, Documentos y Recientes): nuevo botón de mover en cada tarjeta de APK, Documento y archivo Reciente (con soporte de selección múltiple por pulsación larga en Recientes), ampliando el listado de carpetas destino a `Documents`, `Download`, `Music`, `DCIM`, `Pictures`, `Movies` y carpetas personalizadas en la raíz.
* 🔵 **[OPTIMIZACION]**: Indexación inmediata con `MediaScannerConnection` tras mover cualquier archivo genérico preservando su fecha de modificación original.

---

## 🚀 Versión 1.27 (Código: 127) — 23/11/2026
### *Ajuste matemático de rotación de vídeo a pantalla completa y botón de orientación*

* 🔴 **[CORRECCION]**: Solución al recorte y reducción excesiva de tamaño del vídeo al rotar: eliminación del clamping de Compose (`wrapContentSize(unbounded = true) + requiredSize`) y cálculo exacto de la relación de aspecto visual inversa, haciendo que el vídeo rotado ocupe el 100% de la altura o anchura disponible tanto en vertical como en horizontal.
* 🟢 **[NUEVA_FUNCION]**: Botón de orientación de pantalla (ScreenRotation): nuevo botón en la barra superior del reproductor que permite alternar la app entre horizontal (Landscape) y vertical (Portrait) con un solo toque, sin depender del sensor ni del bloqueo de auto-rotación de Android.
* 🟢 **[NUEVA_FUNCION]**: Doble toque para alternar entre "Ajustar" y "Llenar pantalla completa": el doble toque sobre el vídeo ahora alterna entre ajuste proporcional (con barras mínimas si no coincide el ratio) y zoom completo sin bandas negras (Fill Zoom).
* 🔵 **[OPTIMIZACION]**: Restablecimiento automático de orientación: al salir del visor de fotos/vídeos (`onDismiss`), la orientación de pantalla del móvil vuelve inmediatamente a su estado normal sin afectar al resto de la app.

---

## 🚀 Versión 1.26 (Código: 126) — 22/11/2026
### *Rotación instantánea de vídeo y corrección de orientación MP4 sin recodificar*

* 🟢 **[NUEVA_FUNCION]**: Botón de rotación al vuelo en el reproductor de vídeo: icono de giro 90° en la barra superior que rota el vídeo instantáneamente (0°, 90°, 180°, 270°) adaptando las dimensiones de la pantalla sin deformar la imagen ni depender del sensor del móvil.
* 🟢 **[NUEVA_FUNCION]**: Corrección de orientación MP4 sin recodificar (VideoRotationHelper): permite guardar una copia del vídeo con la rotación corregida modificando únicamente los 36 bytes de la matriz de orientación del contenedor (`tkhd` box) con `MediaExtractor` y `MediaMuxer`.
* 🔵 **[OPTIMIZACION]**: Cero pérdida de calidad y velocidad ultrarrápida: al no pasar por transcodificación H.264/H.265 ni decodificar fotogramas, procesa vídeos en menos de 0.5 segundos sin consumir batería ni degradar la nitidez.
* 🟡 **[INTERFAZ]**: Barra flotante Cyberpunk con previsualización de ángulo y botón "Guardar MP4": aparece suavemente cuando se rota un vídeo para guardar directamente la copia en `Movies/FlashGallery` con indexación en `MediaScanner`.

---

## 🚀 Versión 1.25 (Código: 125) — 22/11/2026
### *Selección múltiple por Rango ("Desde aquí hasta allí" / Shift-Click táctil)*

* 🟢 **[NUEVA_FUNCION]**: Selección múltiple por rango ("Desde aquí hasta allí"): permite seleccionar instantáneamente decenas o cientos de fotos y vídeos contiguos. Basta con dejar pulsada la primera foto para iniciar la selección, navegar a la foto de destino y mantenerla pulsada para marcar automáticamente todo el bloque intermedio en 1 milisegundo.
* 🟡 **[INTERFAZ]**: Subtítulo de ayuda interactivo en la barra de selección: muestra claramente *"Mantén pulsada otra foto para rango"* bajo el contador de seleccionados, facilitando el uso sin necesidad de aprender comandos complejos.
* 🟡 **[INTERFAZ]**: Notificación visual y respuesta táctil (Haptic Feedback): vibración háptica instantánea y aviso flotante (Toast) indicando la cantidad exacta de elementos seleccionados en el rango (*"⚡ X fotos seleccionadas en rango"*).
* 🔵 **[OPTIMIZACION]**: Soporte total en carpetas y línea de tiempo: cálculo ultra eficiente de índices tanto dentro de álbumes específicos de apps (WhatsApp, Capturas de pantalla, Cámara) como en la cuadrícula cronológica general.

---

## 🚀 Versión 1.24 (Código: 124) — 02/11/2026
### *Editor de Fotos Integrado: censura por pixelado, flechas de marcado, rotación y modo documento*

* 🟢 **[NUEVA_FUNCION]**: Editor de Fotos integrado de alta velocidad (PhotoEditorDialog): nueva herramienta nativa accesible directamente desde el visor de fotos con anotaciones, marcado, censura y filtros sin necesidad de apps externas.
* 🟢 **[NUEVA_FUNCION]**: Censura y privacidad rápida: herramientas de pixelado/mosaico con el dedo para tapar caras, matrículas o DNI, y rotulador de tachado negro opaco para proteger datos confidenciales antes de compartir.
* 🟢 **[NUEVA_FUNCION]**: Marcado y señalización: dibujo libre, flechas inteligentes automáticas para destacar fallos o detalles, y recuadros de selección con paleta de colores Cyberpunk neón (Cian, Ámbar, Verde, Rojo, Blanco, Negro) y 3 niveles de grosor.
* 🟢 **[NUEVA_FUNCION]**: Filtro Modo Documento / Escáner: conversión a blanco y negro de alto contraste que limpia fondos grises y sombras en fotos de tickets, facturas o pizarras dejando el texto ultra legible.
* 🟢 **[NUEVA_FUNCION]**: Giro, espejo y redimensionado: rotación rápida de 90° en 90°, efecto espejo horizontal y exportación opcional en 1080p o 720p para compartir rápido sin gastar datos.
* 🔵 **[OPTIMIZACION]**: Guardado no destructivo: guarda siempre una copia en Pictures/FlashGallery manteniendo intacta la foto original, con indexación inmediata en MediaScanner.

---

## 🚀 Versión 1.23 (Código: 123) — 02/11/2026
### *Corrección crítica en renderizado nativo de páginas PDF (ARGB_8888)*

* 🔴 **[CORRECCION]**: Corrección crítica en el renderizado de páginas PDF: solución al problema de páginas en blanco con indicador de carga indefinido provocado por el formato RGB_565 no soportado por el motor nativo de Android (PdfRenderer exige estrictamente Bitmap.Config.ARGB_8888) y eliminación de la colisión de hilos (race condition) al sincronizar la lectura de dimensiones bajo Mutex.
* 🔵 **[OPTIMIZACION]**: Resolución adaptativa al ancho físico de pantalla: ajuste dinámico de resolución por pantalla (de 720 a 1440 píxeles) manteniendo nitidez cristalina y eliminando sobreconsumo de memoria RAM al deslizar rápidamente entre páginas.

---

## 🚀 Versión 1.22 (Código: 122) — 02/11/2026
### *Desplazamiento continuo vertical de páginas PDF (Scroll arriba / abajo)*

* 🟢 **[NUEVA_FUNCION]**: Desplazamiento continuo vertical de páginas PDF (Scroll arriba / abajo): sustitución del obsoleto paginador por flechas izquierda/derecha por un lector moderno con LazyColumn que permite deslizarse libremente hacia arriba y hacia abajo por todo el documento.
* 🔵 **[OPTIMIZACION]**: Caché LRU y renderizado thread-safe con Mutex: decodificación asíncrona de páginas en formato RGB_565 con reserva exacta de dimensiones por relación de aspecto (aspect ratio) para evitar saltos o tirones al deslizar, manteniendo un consumo de memoria mínimo y respuesta a 60/120 FPS.
* 🟡 **[INTERFAZ]**: Badge flotante de página y selector de salto rápido: nuevo indicador flotante Cyberpunk semi-transparente en la parte inferior ('X / Y') que al pulsarse despliega un deslizador para saltar instantáneamente a cualquier página en PDFs de muchas páginas.
* 🟡 **[INTERFAZ]**: Gestos táctiles y zoom mejorados: soporte nativo para zoom por pellizco (pinch-to-zoom), desplazamiento libre mientras está ampliado, doble toque para alternar zoom y botón flotante de restablecimiento rápido (1x).

---

## 🚀 Versión 1.21 (Código: 121) — 02/11/2026
### *Guardado y compartición de PDFs desbloqueados sin contraseña*

* 🟢 **[NUEVA_FUNCION]**: Guardado de copias de PDFs sin contraseña: al desbloquear un PDF protegido, el usuario dispone de un nuevo botón directo de descarga (color verde neón) en la barra superior para guardar una copia limpia sin contraseña en la carpeta pública de 'Documentos' del dispositivo con indexación inmediata en MediaScanner.
* 🟢 **[NUEVA_FUNCION]**: Selector interactivo de compartición con o sin clave: al pulsar el botón compartir en un PDF protegido desbloqueado, se despliega un diálogo emergente estilo Cyberpunk que permite elegir entre compartir el PDF limpio sin contraseña, compartir el archivo original protegido con cifrado, o guardar una copia en Documentos.
* 🟡 **[INTERFAZ]**: Diálogo Cyberpunk modal de opciones de compartición: tarjetas interactivas con esquinas redondeadas y colores temáticos distintivos (verde neón para copia desbloqueada, ámbar para original protegido y cian para guardado en almacenamiento local).

---

## 🚀 Versión 1.20 (Código: 120) — 02/11/2026
### *Soporte de PDFs protegidos con contraseña y rediseño de interfaz de desbloqueo*

* 🟢 **[NUEVA_FUNCION]**: Desbloqueo nativo de PDFs protegidos con contraseña: integración del motor de seguridad PDFBox-Android para descifrar documentos protegidos en memoria/caché temporal y visualizarlos inmediatamente con aceleración por hardware en el visor integrado.
* 🟡 **[INTERFAZ]**: Tarjeta Cyberpunk interactiva de desbloqueo: formulario integrado con campo de contraseña, botón para alternar visibilidad (mostrar/ocultar clave), indicador de carga animado y validación de contraseña incorrecta con reintento inmediato.
* 🔴 **[CORRECCION]**: Corrección del recorte visual en el botón 'Abrir en visor externo' dentro del visor PDF: reemplazado IconButton con caja fija de 48dp por Button adaptable con icono y texto completo 'Abrir en visor externo'.

---

## 🚀 Versión 1.19 (Código: 119) — 02/11/2026
### *Visor predeterminado para PDFs y documentos externos, y solución definitiva al mover fotos*

* 🔴 **[CORRECCION]**: Solución definitiva al mover imágenes o vídeos a otra carpeta: se preserva rigurosamente la fecha original de captura y modificación (dateTaken y lastModified), actualizando el registro de MediaStore en su lugar o sincronizándolo sin eliminar el elemento. En la pestaña 'Línea de tiempo' la foto permanece visible en su posición cronológica exacta y en 'De tus apps' pasa a la nueva carpeta.
* 🟢 **[NUEVA_FUNCION]**: Integración en el menú 'Abrir con...' de Android: FlashGallery ahora aparece como opción para abrir archivos PDF, documentos de Office (Word, Excel, PowerPoint), texto y código desde apps externas como WhatsApp, Telegram, navegadores y gestores de archivos.
* 🟡 **[INTERFAZ]**: Apertura instantánea en visor integrado: cuando otra aplicación envía un PDF o documento, FlashGallery lo visualiza directamente en su visor nativo correspondiente (PdfViewerDialog, OfficeDocViewerDialog) mediante streaming seguro por ContentResolver y clonado a caché si es necesario.

---

## 🚀 Versión 1.18 (Código: 118) — 17/10/2026
### *Firma Oficial de Desarrollador FlashChip (Keystore Maestro) y adaptabilidad con fuentes grandes*

* 🟡 **[INTERFAZ]**: Adaptabilidad completa para fuentes grandes (accesibilidad): pestañas superiores convertidas en ScrollableTabRow y botones de modo ('Línea de tiempo' / 'De tus apps') con desplazamiento horizontal suave y protección contra salto de línea (maxLines = 1), eliminando cualquier corte de palabras como 'Document-os'.
* 🟣 **[SEGURIDAD]**: Certificado Maestro Oficial de Desarrollador (flashchip-master.jks): par de claves RSA 4096-bit con validez de 30 años (hasta 2056) emitido a nombre de WoRFReD / FlashChip para acumular reputación y confianza ante Google Play Protect.
* 📝 **[DOCUMENTACION]**: Guía Oficial de Firma para Futuros Proyectos (GUIA_FIRMA_FLASHCHIP.md): manual detallado con credenciales, huellas SHA-256/SHA-1 y ejemplos de configuración en Gradle (Kotlin DSL y Groovy) para reutilizar esta misma firma en cualquier nueva app.
* 🛠️ **[HERRAMIENTA]**: Asistente automatizado de verificación (verificar_play_protect.bat): script para calcular hashes de la APK, copiar la huella SHA-256 al portapapeles y enlazar al formulario oficial de lista blanca de Google Play Protect.

---

## 🚀 Versión 1.17 (Código: 117) — 17/10/2026
### *Zoom por pellizco ultrafluido, desplazamiento libre (pan) y presentacion oficial en GitHub*

* 🔴 **[CORRECCION]**: Reescritura completa del motor tactil de zoom por pellizco (pinch-to-zoom): eliminado el corte abrupto y los tirones en el visor; ahora la ampliacion sigue fielmente los dedos en tiempo real de 1x a 5x con precision continua.
* 🔵 **[OPTIMIZACION]**: Desplazamiento panoramico (pan) suave con limites de contorno para fotos ampliadas: navegar por detalles de la imagen con 1 o 2 dedos sin trabas ni perdida de foco tactil.
* 🔵 **[OPTIMIZACION]**: Doble toque inteligente: amplia de forma centrada hacia el punto pulsado a 2.5x y vuelve con fluidez a 1x con el siguiente doble toque.
* 🔵 **[OPTIMIZACION]**: Mapeo de coordenadas OCR en fotos ampliadas: ahora el long-press para copiar claves y contraseñas (ej. routers) funciona con exactitud milimetrica incluso si el usuario ha hecho zoom previo sobre la pegatina.
* 📝 **[DOCUMENTACION]**: Presentacion oficial bilingüe en GitHub (README.md): documentacion estructurada profesional con insignias dinamicas, arquitectura tecnica, caracteristicas clave, historial de versiones y enlaces oficiales del canal FlashChip de WoRFReD.

---

## 🚀 Versión 1.16 (Código: 116) — 17/10/2026
### *Reconocimiento de texto OCR / Live Text con pulsación prolongada en fotos*

* 🟢 **[NUEVA_FUNCION]**: Reconocimiento de texto en fotos por pulsación prolongada: al dejar pulsado sobre cualquier texto o caracteres dentro de una foto (pegatinas de router WiFi, números de serie, contraseñas, recibos, etc.), la app localiza con precisión el texto bajo el dedo y abre el panel de selección instantáneo.
* 🟢 **[NUEVA_FUNCION]**: Motor OCR Google ML Kit Text Recognition integrado (100% en dispositivo y sin conexión a internet): detecta bloques de texto, líneas y palabras completas en milisegundos con alta fidelidad.
* 🟡 **[INTERFAZ]**: Panel interactivo de selección de texto (OcrSelectionSheet): muestra la clave o texto pulsado en tipografía monoespaciada para evitar confusión entre caracteres (0/O, 1/l/I), con botón 'Copiar clave' en un toque y botón 'Compartir'.
* 🟡 **[INTERFAZ]**: Desglose completo de líneas detectadas: lista individualizada de todos los textos encontrados en la pegatina con botón de copia rápida por cada línea y botones globales para copiar o compartir todo.
* 🟡 **[INTERFAZ]**: Botón de escaneo OCR directo en la barra superior del visor de fotos para escanear a petición sin necesidad de pulsar sobre la pantalla.

---

## 🚀 Versión 1.15 (Código: 115) — 17/10/2026
### *Visor nativo de Office (Word, Excel, PowerPoint) y soporte universal de documentos*

* 🟢 **[NUEVA_FUNCION]**: Visor nativo de documentos de Office (OfficeDocViewerDialog): permite abrir y visualizar directamente sin necesidad de apps externas instaladas archivos de Microsoft Word (.docx, .doc, .odt, .rtf), Excel (.xlsx, .ods, .csv, .xls) y PowerPoint (.pptx, .odp, .ppt).
* 🟢 **[NUEVA_FUNCION]**: Motor de análisis ligero de Office (OfficeDocumentParser): descomprime y analiza estructuras XML nativas (WordprocessingML, SpreadsheetML, PresentationML) extrayendo títulos, párrafos formateados, viñetas, tablas y diapositivas de manera instantánea y con 0 MB de librerías pesadas.
* 🟡 **[INTERFAZ]**: Visualizador de Word con fichas estadísticas (párrafos, palabras aprox., tablas), párrafos con tipografía de lectura clara y tablas integradas.
* 🟡 **[INTERFAZ]**: Visualizador de Excel con selector de hojas (pestañas), cuadrícula bidireccional 2D interactiva con cabeceras fijadas y celdas alternadas.
* 🟡 **[INTERFAZ]**: Visualizador de PowerPoint con tarjetas de diapositivas numeradas, títulos destacados y lista de puntos clave.
* 🟡 **[INTERFAZ]**: Buscador interno de texto con resaltado de coincidencias, botón de copia completa al portapapeles y botón para compartir el documento.
* 🔴 **[CORRECCION]**: Apertura externa robusta en DocRepository: mapa completo de tipos MIME oficiales para toda la suite de Office, delegación de permisos de lectura por FileProvider y notificación guiada si el dispositivo no tiene ninguna app de Office instalada.

---

## 🚀 Versión 1.14 (Código: 114) — 17/10/2026
### *Botón Compartir en selección múltiple, solución recorte de miniaturas y visor de código blindado*

* 🟢 **[NUEVA_FUNCION]**: Botón 'Compartir' en la barra de selección múltiple: permite enviar una o múltiples fotos y vídeos a cualquier aplicación (WhatsApp, Telegram, Drive, etc.) mediante Android ShareSheet con permisos de lectura garantizados.
* 🔴 **[CORRECCION]**: Corrección del recorte de la fila superior: ajuste del margen superior (contentPadding = 76.dp) para que la primera fila de fotos y los iconos circulares de selección ('v') queden completamente visibles y holgados bajo la barra del mes fijada.
* 🔴 **[CORRECCION]**: Solución del cierre inesperado (crash) al abrir dumps de XML y archivos extensos en el visor de código: nuevo preprocesador automático (processRawLines) que formatea y desglosa archivos minificados sin saltos de línea (como picker_dump.xml) en bloques seguros de 400 caracteres.
* 🔵 **[OPTIMIZACION]**: Reestructuración del scroll horizontal en el visor Notepad++ a nivel de contenedor padre, evitando colisiones de ScrollState en Jetpack Compose y activando ajuste de línea (Word Wrap) por defecto para lectura cómoda en móviles.

---

## 🚀 Versión 1.12 (Código: 112) — 17/10/2026
### *Publicación de Release OTA en GitHub y prueba de actualización remota*

* 🟢 **[NUEVA_FUNCION]**: Versión 1.12 publicada oficialmente como release en GitHub con el binario FlashGallery.apk adjunto.
* 🔵 **[OPTIMIZACION]**: Verificación del flujo OTA en vivo: detección de salto de versión desde v1.11 a v1.12, descarga progresiva e instalación desatendida.
* 🔹 **[HERRAMIENTAS]**: Automatización del push a origin main y creación remota de release con GitHub CLI.

---

## 🚀 Versión 1.11 (Código: 111) — 17/10/2026
### *Actualizaciones OTA desde GitHub, diálogo de actualización y publicación automatizada*

* 🟢 **[NUEVA_FUNCION]**: Sistema de comprobación de actualizaciones OTA desde GitHub Releases: comprueba automáticamente o a petición si existe una nueva versión comparando Semantic Versioning (vX.YY).
* 🟡 **[INTERFAZ]**: Diálogo de actualización OTA (OtaUpdateDialog) estilo Cyberpunk: muestra notas de versión (changelog), tamaño, botón de descarga con barra de progreso porcentual y botón para instalar.
* 🟢 **[NUEVA_FUNCION]**: Descarga interna de APK en caché segura e instalación directa mediante FileProvider e Intent de PackageInstaller de Android.
* 🟡 **[INTERFAZ]**: Botón interactivo en el diálogo "Acerca de" (AboutDialog) para buscar actualizaciones OTA manualmente con respuesta instantánea.
* 🔹 **[HERRAMIENTAS]**: Script autónomo actualizar_y_probar.bat mejorado: integra GitHub CLI (gh) y MinGit portables en SDK_Gradle, autodetecta sesión de GitHub o inicia login guiado, gestiona repositorio remoto origin, compila, prueba por ADB y publica releases oficiales en GitHub con FlashGallery.apk adjunto.

---

## 🚀 Versión 1.10 (Código: 110) — 17/10/2026
### *Visor nativo de PDF y Visor de código estilo Notepad++ con coloreado de sintaxis*

* 🟢 **[NUEVA_FUNCION]**: Visor nativo de documentos PDF (PdfViewerDialog): renderizado de páginas de alta resolución mediante PdfRenderer de Android, paginador con slider, gestos táctiles de zoom y desplazamiento (pan) y botón para compartir o abrir en visor externo.
* 🟢 **[NUEVA_FUNCION]**: Visor de código y texto estilo Notepad++ (CodeTextViewerDialog): visualizador profesional para archivos XML, JSON, HTML, TXT, LOG, INI, scripts y código fuente.
* 🟡 **[INTERFAZ]**: Motor de coloreado de sintaxis (SyntaxHighlighter): etiquetas en FlashCyan, atributos en celeste/ámbar, cadenas en coral/naranja, comentarios de bloque y línea en verde Notepad++ (itálica), y palabras clave en morado.
* 🟡 **[INTERFAZ]**: Columna lateral de números de línea (Gutter) estilo Notepad++ sincronizada con el scroll vertical de alto rendimiento (LazyColumn).
* 🟢 **[NUEVA_FUNCION]**: Buscador integrado en archivos de texto: localizador de palabras clave con contador de coincidencias y botones arriba/abajo para navegar entre líneas coincidentes.
* 🟢 **[NUEVA_FUNCION]**: Conmutador de ajuste de línea (Word Wrap) para alternar entre desplazamiento horizontal sin cortes y salto de línea automático.
* 🟢 **[NUEVA_FUNCION]**: Botón de copia rápida de todo el documento al portapapeles y botón para abrir en editor externo si se desea modificar.

---

## 🚀 Versión 1.09 (Código: 109) — 17/10/2026
### *Eliminación de cabecera duplicada y separador de meses minimalista*

* 🔴 **[CORRECCION]**: Eliminado el encabezado duplicado al inicio: el primer mes ya no dibuja una segunda barra debajo de la barra sticky fija.
* 🟡 **[INTERFAZ]**: Rediseño del separador de meses dentro del scroll a formato minimalista ("solo letras"): línea sutil, tipografía limpia ("Septiembre 2026 • 24 elem.") y enlace discreto de texto para seleccionar.

---

## 🚀 Versión 1.08 (Código: 108) — 17/10/2026
### *Selector interactivo de salto rápido a Mes y Año*

* 🟢 **[NUEVA_FUNCION]**: Al pulsar la cabecera fija del mes en la parte superior ("Octubre 2026 ▾"), se abre un diálogo interactivo para saltar de fecha en el tiempo.
* 🟡 **[INTERFAZ]**: Selector de años mediante chips horizontales filtrando solo los años que contienen fotos reales.
* 🟡 **[INTERFAZ]**: Cuadrícula de meses disponibles para el año seleccionado, indicando cantidad de fotos/vídeos y resaltando el mes actual.
* 🟢 **[NUEVA_FUNCION]**: Botón de acceso rápido "Ir al principio (Más recientes)" y salto instantáneo (scrollToItem) sin tirones.

---

## 🚀 Versión 1.07 (Código: 107) — 16/10/2026
### *Modo Selección Múltiple y ajuste de sensibilidad de deslizamiento*

* 🟢 **[NUEVA_FUNCION]**: Modo selección por pulsación larga (long press) en cualquier foto o vídeo para seleccionar varios elementos.
* 🟢 **[NUEVA_FUNCION]**: Barra contextual de acciones: contador de seleccionados, seleccionar todo, mover a otra carpeta y eliminación masiva con confirmación.
* 🔵 **[OPTIMIZACION]**: Ajuste de sensibilidad del visor táctil (snapPositionalThreshold = 0.15f) para cambiar de foto con un deslizamiento de dedo más corto y suave.

---

## 🚀 Versión 1.06 (Código: 106) — 16/10/2026
### *Desbloqueo de gestos en visor, hoja EXIF detallada y gestión de botón Atrás*

* 🔴 **[CORRECCION]**: Desbloqueo de gestos de deslizamiento en HorizontalPager: desactivación de detectTransformGestures a zoom 1x para que no intercepte el cambio de foto.
* 🔴 **[CORRECCION]**: Corrección del botón 'i' de información EXIF: integrada directamente en el visor para evitar conflictos de ventana (WindowManager) en Android.
* 🟢 **[NUEVA_FUNCION]**: Ficha técnica detallada EXIF: muestra resolución, cámara, apertura (f-number), velocidad de obturación, ISO, distancia focal, fecha exacta, tamaño y GPS.
* 🔴 **[CORRECCION]**: Control total del botón físico/gestual Atrás del móvil (BackHandler) para retroceder vistas o cerrar visores sin minimizar la aplicación.

---

## 🚀 Versión 1.05 (Código: 105) — 16/10/2026
### *Navegación gestual táctil pura y limpieza de interfaz*

* 🟡 **[INTERFAZ]**: Eliminación de flechas físicas en los bordes del visor a pantalla completa.
* 🟢 **[NUEVA_FUNCION]**: Control 100% gestual deslizando el dedo (swipe) hacia la izquierda o derecha para pasar de foto.
* 🟡 **[INTERFAZ]**: Eliminación del pie de página redundante ("by WoRFReD"), centralizándolo con estilo en la barra superior.

---

## 🚀 Versión 1.04 (Código: 104) — 16/10/2026
### *Visor a pantalla completa con paginador horizontal*

* 🟢 **[NUEVA_FUNCION]**: Implementación de visor a pantalla completa (MediaViewerDialog) para fotos y reproducción de vídeos.
* 🟢 **[NUEVA_FUNCION]**: Integración de HorizontalPager de Jetpack Compose para navegar entre fotos anteriores y siguientes en el visor.
* 🟡 **[INTERFAZ]**: Cabecera fijada (Sticky Header) de mes en la línea de tiempo que permanece anclada al hacer scroll.

---

## 🚀 Versión 1.03 (Código: 103) — 16/10/2026
### *Carga instantánea de fotos y línea de tiempo por meses*

* 🔵 **[OPTIMIZACION]**: Sistema de carga progresiva ultrarrápida: el primer lote de miniaturas (60 fotos) se muestra en menos de 30 milisegundos sin congelar la app.
* 🟡 **[INTERFAZ]**: Sustitución de la burbuja flotante de fecha por separadores temporales fijos por meses (ej. "Octubre 2026", "Septiembre 2026").
* 🔵 **[OPTIMIZACION]**: Eliminación de indicadores circulares de carga bloqueantes en la pestaña de fotos para experiencia instantánea.

---

## 🚀 Versión 1.02 (Código: 102) — 15/10/2026
### *Permisos de almacenamiento en Android 11+ para APKs y Documentos*

* 🔴 **[CORRECCION]**: Solución al problema de pestañas de APKs y Documentos vacías por restricciones de permisos en Android 11 o superior.
* 🟢 **[NUEVA_FUNCION]**: Añadida solicitud de permiso especial MANAGE_EXTERNAL_STORAGE (Acceso a todos los archivos) con comprobación dinámica y redirección automática a Ajustes si no está concedido.
* 🟢 **[NUEVA_FUNCION]**: Escaneo recursivo optimizado de almacenamiento para instalación de APKs y lectura de PDF, Word, Excel, etc.

---

## 🚀 Versión 1.01 (Código: 101) — 14/10/2026
### *Creación inicial, compilación y estructura base*

* 🔵 **[OPTIMIZACION]**: Migración de ruta de disco Z: a C: para acelerar los tiempos de compilación de Gradle.
* 🔴 **[CORRECCION]**: Corrección de errores Kotlin/Compose: MutableSetOf, Box import, derivedStateFlow y sobrecarga de funciones Text.
* 🟢 **[NUEVA_FUNCION]**: Implementación de 3 pestañas principales: Fotos y Vídeos, APKs del dispositivo y Documentos.
* 🟡 **[INTERFAZ]**: Tema Cyberpunk oscuro (BgDark, SurfaceDark, FlashCyan, FlashAmber, TextPrimary).
* 🟢 **[NUEVA_FUNCION]**: Identificación y agrupación de fotos por aplicación de origen (WhatsApp, Cámara, Telegram, etc.).

---

