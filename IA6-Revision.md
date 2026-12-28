# IA6 · Revisión del APK de IA5

Rama `feat/ia5-post-ia6-r01-r19`. Código del APK anterior `75c8856f8ce7eefbe3ae8cebf0eccde205874cc4`, identificado en IA5.md. Inicio de revisión y referencia visual de main `71a7c40a222177d36a34082cf4d3ce4ad52cb3f9`. Identidad `com.mochyy.mochymusic.debug`, 1.0.0-dev.1 (1000). Josias autorizó el cambio de firma. Usar la firma experimental persistente de IA6. Al cambiar de certificado se necesita copia de seguridad y reinstalación si Android rechaza la actualización.

Cambios en `029ec1b` (R01–R13), `b62d7df` (R14–R16 y ajustes compartidos), `593cf89` (prueba de sala) y `50a2637bb87c7182188b37eb7932c1be9fc0c034` (R13, al entrar desde Versión). No se ha integrado ni publicado una versión.

## Resultados por requerimiento

La tabla separa las comprobaciones realizadas de la aceptación visual o funcional pendiente. Las entradas de código indican revisión o comparación de fuentes, sin afirmar ejecución.

|ID|Cambio|Evidencia disponible|Pendiente de validación|
|---|---|---|---|
|R01|PlaylistDetail, contorno único. El círculo se adapta al radio de la miniatura y su margen al entrar|Prueba de geometría y desplazamiento de ida y vuelta en Tus me gusta en ambos temas|Recorrido con las distintas portadas y artista circular|
|R02|BottomSheetPlayer, solo las tres acciones de Letras usan material convencional|Comparación del cambio, favorito y opciones en Android|Compartir con letra disponible|
|R03|MiniLens y GlassKit, usar el fondo efectivo del encabezado encima del contenido capturado|Código compartido en Inicio, artista, búsqueda, género, AudioLab y detalle. Transición de fondo cromático a sólido en Tus me gusta con ambos temas|Scroll y ambos lados con cristal y desenfoque progresivo|
|R04|ArtistDesign y BackdropEffectScope, igualar densidad, tamaño de capa y recorte exterior|Prueba de tres radios a escala 1, 0,33 y 0,25|Inspección del carrusel con efectos acelerados|
|R05|QueueScreen, retirar el relleno de reposo|Fila actual sin sombreado, con acento y acciones, en pausa|Espectro durante audio real|
|R06|QueueScreen, reposicionar por identificador de ventana desde el asa, sin cambiar la pista activa|Se movió la pista 5 antes de la 4. La 2 siguió seleccionada. Prueba de 100 pistas en ambos sentidos|Salto real, lista larga y gesto cancelado en dispositivo|
|R07|FxDiagram, impulso y reflexiones con decaimiento mediante el reloj de Audio FX|Fotogramas del impulso en claro y despliegue de parámetros con el interruptor|Fluidez y efecto audible|
|R08|AudioFxPictures, historial, limitador y medición de reducción|Comparación de funciones con 1.4.2. En claro se modificaron el realce de 4 a 7 dB y la compresión del 30 al 65 %|Medición con señal de audio real|
|R09|StageCard, StageScreen y StageRoom, animación histórica y FxPage de main|Comparación histórica y prueba de proyección de fuentes al rotar y cambiar dimensiones. En claro se abrió la sala, se seleccionó Izquierda y se desplazó el punto a 1,3 m a la derecha|Salida real, gestos multitáctiles y persistencia|
|R10|LikedCover, mantener la extracción de 1.4.2 presente en IA5 y aislar la selección de colores|Código histórico y prueba de paleta vacía, individual, múltiple y modificada. Inicio y colección mostraron 15 favoritos tras quitar uno|Comparar todas las superficies|
|R11|ProfileScreen y ProfileCover, gradiente extendido, logo en ausencia de foto y botones de radio menor|Perfil sin foto en ambos temas|Foto personalizada y navegación de ambos botones|
|R12|UpdateSheet, quitar solo las placas de los iconos|Abrir versión, desplazar y acceder a Acerca de en oscuro|Enlaces externos y comprobación remota de versión|
|R13|AboutSheet y VersionRing, ondas de OPUS, vinilo sin letras y lema anterior|Cambio de fotograma del vinilo en claro y comparación de créditos y enlaces. Desde versión se encontró solapamiento del panel anterior y se corrigió con hidePrevious|Repetir esa ruta tras el ajuste y comprobar enlaces externos|
|R14|MenuSheet, PopupSheet y PlaybackSpeedSheet, mostrar solo el panel activo|Cambiar a 1,35× y 1,20×, activar guardado por pista, restablecer a 1×, aceptar y volver|Persistencia de valores distintos tras cambiar de canción y resultado audible|
|R15|SleepTimerSheet, SleepTimer y MusicService, ancho completo y atenuación optativa de 10 s|Preajustes conservados. Se probó activar atenuación, ajustar de 30 a 31 min, iniciar, pausar, sumar un minuto, cancelar y seleccionar fin de canción. Prueba con reproductor simulado de expiración, pausa y restauración de volumen|Oír atenuación y parada al final de una canción real|
|R16|GestureScreen, CustomisationEffects y CustomisationCards, seis grupos adaptables|Recorrido de los seis grupos en claro. Inventario de código sin pérdidas de 14 apartados, 28 identificadores, destinos de búsqueda y demostraciones|Recorrido completo con cada modo, tamaños de texto y persistencia|

## Procedencia de las funciones recuperadas

Origen `opus-v1.4.2` (`6f40ec6b8280819804e8b7a808edc00d9780e52d`), rutas bajo `app/src/main/kotlin/com/mochyy/mochymusic/`.

- R08 · `ui/screens/audiolab/AudioFxPictures.kt:77–147`, LevelHistory y LoudnessPicture. Conexión en `AudioFxScreen.kt:134`. Tinta del tema actual.
- R09 · `ui/screens/audiolab/stage/StageCard.kt:33,54–78`, StagePicture. Se conserva roomInk de la rama para el contraste.
- R10 · `db/DatabaseDao.kt:2261–2262` (likedCovers), `ui/theme/CoverThemeColor.kt:63–166` (extractLikedArtworkColors y artworkAmbientPalette) y `ui/component/LikedCover.kt:52–93` (LikedCoverColors.of y rememberLikedCoverColors). Mismo algoritmo en la base. Sin restaurar presentación.

Lema propuesto, pendiente de aprobación y sin aplicar en la app, «Cada escucha lleva tu firma».

## Ensayo de la revisión y continuidad

- Se ensambló `:app:assembleArm64FossDebug`. APK experimental ARM64 para Android 7 o posterior, 134,9 MB. `apksigner verify`, alineación y prueba de integridad del ZIP correctas. Se conserva el paquete de IA5, con certificado de desarrollo de IA6, distinto del de IA5. Las dos firmas experimentales no son intercambiables. Guardar una copia antes de desinstalar IA5. La versión oficial tiene otra identidad.
- SHA-256 del archivo `8c698e5decba6d429a6c804df531f50000832c0e748a4f7b114d02955f8aeb6d`. SHA-256 del certificado experimental `65200d762a405444052f9fca26c61a3aa181212a73e5e74a2ab48d6574a87355`.
- Se comprobó la descarga desde el servidor local. La respuesta completa, un intervalo de bytes y la concatenación de las 17 partes coincidieron con el APK. En navegador se verificaron reanudación tras recarga, reintento de un bloque interrumpido, detección de parte faltante, unión manual en orden inverso y SHA-256. No se ha probado la conexión externa del usuario.
- En las dos ejecuciones de `:app:testArm64FossDebugUnitTest` pasaron 529 de 534 pruebas, sin omisiones. Pasaron las cinco de Ia6RevisionTest. La tarea de pruebas falla por las cinco aserciones siguientes. La tarea de empaquetado terminó correctamente. Los archivos de esas pruebas y las áreas indicadas no cambiaron frente a IA5. Al no repetir la suite sobre el código base de IA5 no se atribuye el origen de los fallos.

|Prueba|Fallo que queda por reproducir de forma aislada|
|---|---|
|CrossmixTest.kt, 438|Mezcla de barrido de 9,62 s|
|ModuleSecurityTest.kt, 292|Filtrado de rutas de módulos|
|ModuleSheetsParserTest.kt, 136|Texto de información de pista|
|AppSecurityHardeningTest.kt, 177|URL permitida y nombre de archivo del verificador de APK|
|AgslTranspilerTest.kt, 171|El píxel central y su vecino se igualaron en el desenfoque por caja|

Se instaló la variante universal de ensayo de `b62d7df` con el identificador del banco de pruebas `app.opus.experimental.debug`, 1.0.0-dev.7. Por eso las capturas de versión muestran otro número. Los últimos cambios de código respecto a esa ejecución son una prueba y el ajuste de superposición en R13. El emulador OpusUI usa Android 11 x86_64, 540 × 1200, sin KVM ni salida de audio, con 16 canciones de prueba. Hubo un aviso de aplicación sin respuesta en el arranque. Al elegir Esperar se pudo continuar. No se ha identificado su causa.

Se recorrieron pantallas en ambos temas, con material convencional por compatibilidad. La ejecución no cubre cada combinación de tema, Liquid Glass normal, rendimiento y desactivado, ni el desenfoque progresivo acelerado. Las pruebas de selección del modo y geometría no evalúan el renderizado en GPU. El siguiente paso es instalar el ARM64 en un Android compatible con los efectos y completar esa matriz, los pendientes de la tabla, la reproducción audible y la comprobación del arranque. Mantener la misma rama y el certificado experimental de IA6.
