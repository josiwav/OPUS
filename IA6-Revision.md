# IA6 · Revisión del APK de IA5

Rama `feat/ia5-post-ia6-r01-r19`. Código del APK anterior `75c8856f8ce7eefbe3ae8cebf0eccde205874cc4`, identificado en IA5.md. Inicio de revisión y referencia visual de main `71a7c40a222177d36a34082cf4d3ce4ad52cb3f9`. Identidad `com.mochyy.mochymusic.debug`, 1.0.0-dev.1 (1000). Josias autorizó el cambio de firma. Usar la firma experimental persistente de IA6. Al cambiar de certificado se necesita copia de seguridad y reinstalación si Android rechaza la actualización.

|ID|Intervención y archivo principal|Comprobación pendiente|
|---|---|---|
|R01|PlaylistDetail, un solo contorno y radio interpolado con la entrada de la miniatura|Desplazamiento reversible|
|R02|BottomSheetPlayer, glass desactivado en las tres acciones de Letras|Acciones|
|R03|MiniLens, superponer el campo real del encabezado a la captura de contenido|Cristal acelerado|
|R04|ArtistDesign, misma escala de densidad y tamaño en BackdropEffectScope, esquinas coincidentes en ArtistDesign|Desplazamiento del carrusel|
|R05|QueueScreen, retirar relleno de reposo|Pausa y toque|
|R06|QueueScreen, priorizar el asa en pendientes y validar la sección al soltar|Cola normal y aleatoria|
|R07|FxDiagram, impulso, ecos y decaimiento con el reloj de Audio FX|Movimiento|
|R08|AudioFxPictures, recuperar historial, limitador y medición de reducción|Variar realce y compresión|
|R09|StageCard, StageScreen y StageRoom, animación histórica y FxPage de main|Sala, fuentes y salida|
|R10|LikedCover, conservar la selección histórica ya presente y aislarla para pruebas|Comparación de paletas|
|R11|ProfileScreen y ProfileCover, extender color y reducir radio de botones|Foto y logo|
|R12|UpdateSheet, quitar placas de iconos|Acciones|
|R13|AboutSheet y VersionRing, ondas y vinilo exclusivo de Acerca de|Rotación y enlaces|
|R14|MenuSheet, PopupSheet y PlaybackSpeedSheet, panel único y controles del tema|Velocidad, tono y guardado por pista|
|R15|SleepTimerSheet, SleepTimer y MusicService, paneles de ancho completo y atenuación opcional de los últimos 10 s|Pausa, cancelación, tiempo y fin de pista|
|R16|GestureScreen, CustomisationEffects y CustomisationCards, seis grupos adaptables|Inventario comprobado. Falta recorrer controles|

Comprobados por comparación de fuentes R02, R08–R10 y R13–R16, incluidos los 14 apartados, 28 identificadores de preferencias y búsqueda y las demostraciones de Personalizar. La primera compilación ARM64 parcial pasó. Al compilar la variante de prueba se corrigió la ubicación de OptIn en GestureScreen. Siguiente paso, probar el conjunto, verificar ARM64 y firmar.

Origen `opus-v1.4.2` (`6f40ec6b8280819804e8b7a808edc00d9780e52d`), rutas bajo `app/src/main/kotlin/com/mochyy/mochymusic/`.

- R08 · `ui/screens/audiolab/AudioFxPictures.kt:77–147`, LevelHistory y LoudnessPicture. Conexión en `AudioFxScreen.kt:134`. Tinta del tema actual.
- R09 · `ui/screens/audiolab/stage/StageCard.kt:33,54–78`, StagePicture. Se conserva roomInk de la rama para el contraste.
- R10 · `db/DatabaseDao.kt:2261–2262` (likedCovers), `ui/theme/CoverThemeColor.kt:63–166` (extractLikedArtworkColors y artworkAmbientPalette) y `ui/component/LikedCover.kt:52–93` (LikedCoverColors.of y rememberLikedCoverColors). Mismo algoritmo en la base. Sin restaurar presentación.

Lema propuesto, pendiente de aprobación y sin aplicar en la app, «Cada escucha lleva tu firma».
