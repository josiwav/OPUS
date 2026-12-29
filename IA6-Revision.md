# IA6 · Revisión del APK de IA5

Rama `feat/ia5-post-ia6-r01-r19`. Código del APK anterior `75c8856f8ce7eefbe3ae8cebf0eccde205874cc4`, identificado en IA5.md. Inicio de revisión y referencia visual de main `71a7c40a222177d36a34082cf4d3ce4ad52cb3f9`. Identidad `com.mochyy.mochymusic.debug`, 1.0.0-dev.1 (1000). Josias autorizó el cambio de firma. Usar la firma experimental persistente de IA6. Al cambiar de certificado se necesita copia de seguridad y reinstalación si Android rechaza la actualización.

Cambios en `029ec1b` (R01–R13), `b62d7df` (R14–R16 y ajustes compartidos), `593cf89` (prueba de sala) y `50a2637bb87c7182188b37eb7932c1be9fc0c034` (R13, al entrar desde Versión). Estos resultados iniciales se amplían al final del documento.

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

## Seguimiento de la revisión de fallos

Se repitieron las cinco clases con fallo sobre `81f5570`. Se reprodujeron los cinco fallos y pasaron 59 de las 64 pruebas. Tras corregirlas, la compilación y la ejecución de Gradle terminaron correctamente en `ff7350b97496ff9ef1622c39d89dba5ae028a2fe`. Los resultados de esta sección sustituyen al recuento anterior para esa revisión.

|Área|Causa y corrección|Pruebas finales|
|---|---|---|
|Crossmix|El plan de reserva podía mezclar durante 10 s o seguir un ritmo que excedía el límite. Se acotó su reloj respetando la longitud configurada. El resto de las mezclas valida los tiempos sobre el compás y el ajuste de tempo reales de cada salida.|30/30|
|Rutas de módulos|La clasificación protegía login pero faltaba el nombre anterior youtube_login. Ambos quedan protegidos, incluso con parámetros.|14/14|
|Texto de canción|La descripción dependía del resultado de traducción. Se muestra la fuente disponible y se deja de utilizar una traducción cuando cambia el original.|8/8|
|Verificación del APK|La prueba conservaba el nombre del antiguo propietario. Ahora exige josiwav/OPUS y rechaza expresamente la URL anterior. Se mantuvo intacta la validación de producción.|10/10|
|Desenfoque por software|El filtro truncaba los canales seis veces e ignoraba filas y columnas aisladas. Se ponderan los bordes y se redondea al valor más cercano en cada paso. Se conservan las aserciones de simetría y contraste.|5/5|

En `b0da381` se corrigieron esas cinco causas. En `ff7350b` se adelantó la lectura asíncrona de preferencias de mezclador y Audio Lab después de restaurar el perfil. Un registro anterior del emulador mostraba al hilo de interfaz esperando dichas preferencias durante la inicialización del servicio. El último aviso del primer ensayo identificó al servicio de música y una espera de foco, sin una traza completa de la aplicación que demuestre una causa única. R15 también corrige la carrera entre pausar y vencer el temporizador. Al finalizar una canción se prueba el fin de lista, el salto automático, la cancelación y la ausencia de una segunda pausa.

|Conjunto de pruebas de JVM|Pasaron|Fallaron|Omitidas|
|---|---:|---:|---:|
|Aplicación ARM64 Foss Debug|538|0|0|
|Módulos Apple Music, Bridge, JioSaavn y Monochrome|38|0|0|
|Proveedores Canvas, Genius, Innertube y Musixmatch|21|0|0|
|Total|597|0|0|

APK experimental intermedio `OPUS-Experimental-ff7350b.apk`. Mismo paquete, versión y certificado de IA6 que el primer APK de la revisión. SHA-256 `48cd8f9db40efd72bbe5a3bd64a8b74b7388b75defe4dee70a9d0ab05f64d24f`. Verificados el certificado, alineación, integridad, descarga directa, intervalos, unión de 17 partes y reanudación con corte simulado. No se realizó publicación oficial.

### Comprobación del arranque y de los paneles

En Android 11 con la compilación de prueba de `ff7350b`, el sistema agotó el plazo del servicio de música a las 23:29:38. La primera pantalla se mostró a las 23:29:45 y el reproductor se conectó a las 23:29:58. La precarga de preferencias por sí sola resultó insuficiente. Se aplazó la conexión en frío hasta el primer dibujo, con cancelación al detener la actividad. La conexión sigue siendo inmediata si el servicio ya está en marcha o la ventana se ha dispuesto antes.

R11–R13 · Se repitió en oscuro la ruta Inicio → Perfil → Versión → desplazamiento → Acerca de la app. El vinilo quedó visible sin la ficha anterior y se comprobó un solo indicador de arrastre. El dispositivo de prueba indicó que no podía consultar actualizaciones. No se lanzó la instalación de una actualización oficial.

### Repetición con el código 56720bf

- Se ejecutaron la compilación Kotlin, el ensamblado ARM64 Foss Debug y las 597 pruebas de JVM indicadas arriba. Cero fallos y cero omisiones en los informes de Gradle. Se repitieron 16 comprobaciones de código, incluidas las comparaciones con 1.4.2 y el inventario de Personalizar.
- El APK `OPUS-Experimental-56720bf.apk` está firmado con el certificado experimental de IA6. Mismo identificador, versión y clave que el APK intermedio. SHA-256 del archivo `3383003f7aa35e4c757874d1fd6d097f813d7e6d4abcda3d7b5f9009909c9079`. Validación de alineación, integridad, firma y descarga local completa, por rango y en 17 partes con reanudación y reintentos.
- Las pruebas en Android usaron el mismo código para una variante universal de ensayo, aislada en `app.opus.experimental.ia2switches`, en emuladores x86_64 sin KVM ni salida audible. La actualización de esa variante conservó las 16 pistas del banco de pruebas. Se registraron avisos de lentitud, incluido System UI. Los tiempos no representan el rendimiento de un teléfono.
- En los arranques de la actividad de prueba en Android 11 (PID 4714) y 13 (PID 2612 y 2955) se dibujó la actividad y se conectó el reproductor sin agotar el plazo de inicio del servicio. En Android 11 el comando de espera de ADB venció antes de observar la actividad, que sí terminó de abrirse según los eventos del sistema, la conexión y las capturas. En Android 13 pasaron las nueve pruebas instrumentadas de orden de álbumes y cola.
- R01, R03, R04 · El banco de pruebas externo montó PlaylistTopBar y ArtistReleasePager en Android 13 con fondo y datos de prueba. Se activaron los tres modos efectivos y ambos temas, con tres posiciones de transición y el desenfoque superior activado en la posición intermedia. Se comprobó el estado efectivo de Compose. Se repitió la serie porque un diálogo del sistema ocultó parte de la primera. Se revisaron las 18 imágenes de la segunda serie. El encabezado se vuelve sólido con el color del tema y las tarjetas conservan un contorno único. Son estados de componentes, sin simular todos los gestos de la matriz.
- R02, R05, R06, R10 · Android 11 mostró los colores de la colección. Se reprodujo audio PCM local. La sesión de medios confirmó 16 elementos y avance de la pista 16 de 37 a 115 segundos a velocidad normal. Se observó la transición a la 15 y el cambio a la 14. Se utilizaron letras de prueba marcadas como Manual después de comprobar que el primer inicio limpiaba las que el banco había marcado como descargadas.
- R02 · En Android 11 se verificaron los tres botones con letra disponible. Compartir permitió seleccionar una línea, habilitó la acción y permitió cancelar. Se quitó y restauró el favorito y se abrió el menú de opciones. La prueba terminó antes del envío a otra aplicación.
- Durante una transición de pista, tras reiniciarse System UI, Android 11 registró una espera de entrada de más de cinco segundos. La traza recogida muestra recomposición del reproductor en OpusPlaybackInfo. Un comando posterior de pausa de ADB, ejecutado como root, llegó sin paquete de controlador y Media3 lanzó `IllegalArgumentException: packageName should be nonempty`. El servicio agotó el plazo del sistema al reiniciarse en segundo plano y luego se recuperó. Con los controles de la aplicación se repitieron la apertura de Letras, el cambio de pista y la selección para compartir en pausa y reproduciendo, sin reproducir el cierre ni la espera. No se modificó Media3 para aceptar un controlador sin identificar. La recuperación tras la muerte del proceso y la fluidez con carga alta quedan pendientes en hardware físico.
- R05–R06 · En el primer arrastre durante la reproducción el emulador registró otro aviso por tiempo de entrada mientras dibujaba las capas de Compose. No se confirmó ese movimiento. Repetido tras recuperarse, con la pista 10 en pausa, el arrastre de la 8 por encima de la 9 conservó los 31 s de la pista 10 y Siguiente reprodujo la 8. Durante la reproducción de la 8 se arrastró la 9 por debajo de la 7. Se mantuvo activa la 8 y Siguiente reprodujo la 7, verificado en la pantalla y en MusicService. La fila activa se mostró sin sombreado, con acento y espectro.
- R16 · GlassControlsTest se detuvo por una API de accesibilidad de Android 14 ausente en Android 13. Además, su expectativa de primer encendido en Rendimiento estaba desactualizada respecto a LiquidMode y LiquidModeTest. Al comprobar el modo seleccionado, el árbol de accesibilidad tampoco reflejaba la selección visible del panel. La prueba ahora consulta la semántica de Compose del panel de ensayo y sigue pulsando los controles reales. Se comprobó la preferencia guardada después de cada gesto. Pasó en Android 13 con Refracción inicial, Rendimiento, vuelta a Refracción, apagado, restauración del último modo, interruptor de encabezado independiente y selección final de Rendimiento. No se modificaron los valores de producción para pasar la prueba.
- En total pasaron 11 casos de Android en ejecuciones separadas, nueve de AlbumOrderTest, uno de componentes y uno de controles. No se ejecutó el instalador de actualizaciones oficiales. Continúan pendientes la percepción del audio y el rendimiento en un teléfono ARM64, las combinaciones visuales no cubiertas por la matriz de componentes y los casos específicos sin evidencia de ejecución de la tabla inicial. No se creó una release.
