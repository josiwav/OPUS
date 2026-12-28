# OPUS · IA6

Base de main `512dff358257d3b9422c1a5824735a189abb5a5d`. Rama abierta `codex/ia6-r01-r19`. Código de la candidata `28c2a1a`. Sin integración ni publicación. Inventario completo con `git diff --name-status 512dff3 HEAD`.

## Cambios y comprobaciones

Los 19 cambios están implementados. Cada fila distingue el alcance comprobado de la aceptación pendiente. Los controles estáticos de los 19 apartados se adjuntan en contracts.py y contracts.log. Las capturas corresponden al emulador OpusUI con Android 11, 540 × 1200, datos de prueba y sin aceleración KVM. Las capturas con Final en el nombre son del APK de `28c2a1a`, incluida la comparativa V27–V32. La primera pasada en `dddd13e` precede a los ajustes de esquinas de R02 y de contraste, altura y botón de reinicio de R19.

| ID | Cambio y archivos principales | Prueba realizada | Falta verificar |
|---|---|---|---|
| R01 | Radio común 10 px y valor personalizado en PreferenceKeys, Artwork, Items y vistas de portadas | Prueba de valor ausente y valores guardados. Mini, lista y portada grande en capturas | Selector en vivo en todas las vistas |
| R02 | Esquinas de filas, acciones y demostraciones en SwipeActions, SwipePreview y GestureScreen | Prueba geométrica, arrastre y cancelación en ambos sentidos. Añadir a la cola ejecutado con Pista 11 en el APK final | Demás acciones y demos |
| R03 | Fondos de iconos en SettingsAppearance, SettingsGroup y MochySettings | Ajustes en ambos temas | Recorrido de las demás vistas |
| R04 | Suavizado del extremo en TopFadeBlur y GlassKit | Curva, extremos y monotonía | Scroll con desenfoque acelerado en Android 12+ |
| R05 | Botones Media3 en MusicService | Cuatro estados de aleatorio y favorito desde la app en media.txt | Control inverso, posiciones y tintes en la isla de HyperOS |
| R06 | Material del reproductor en BottomSheetPlayer, SongInfoRow y OpusPlayerPresentation | Selección por versión y modo. Reproductor en API 30 | Normal, rendimiento y desactivado con GPU compatible |
| R07 | Aviso temporal de ruta en OpusPlayerPresentation | Revisión de las fuentes de salida y ausencia en teléfono | Conectar, cambiar y desconectar Bluetooth, Cast y DAC |
| R08 | Líder por escucha en LibraryCollectionPages | Prueba de cuadrícula sin líder, con favorito y externo, sin duplicados | Actualización del historial y navegación |
| R09 | Accesos redundantes en colección, AlbumScreen y ambos menús de álbum | Comprobación de rutas locales y en línea | Navegación dentro y fuera del álbum |
| R10 | Retratos en TopPicksShelf | Pruebas de uno, tres, repetidos e insuficientes | Destinos y retratos de red |
| R11 | Cabecera vinculada a favoritos en ProfileCover y ProfileScreen | Perfil en ambos temas, saludo, vinilo inicial y botones | Perfil con foto y paleta personalizada |
| R12 | Paleta de cada icono en ModuleScreen | Pruebas de color, monocromo y vacío en dos fondos | Catálogo real y descarga de imágenes |
| R13 | Retirada de Larp de fuentes, ajustes y recursos | Búsqueda sin referencias, recursos XML y actualización | Migración con la antigua opción activa |
| R14 | Paneles de canción fuera del elemento de altura no acotada en PopupSheet y SongMenuActions | Ver reproducción del problema debajo | Cierre original en el dispositivo afectado, audio activo y otros accesos |
| R15 | Separador centrado en StorageScreen | Comprobación de ancho y alineación | Medición en pantalla |
| R16 | Alturas reducidas en AudioLabKit, EqualizerScreen, AudioPassScreen y CrossmixSettingsScreen | Espaciado en DAC y control de Transición en claro | Texto ampliado y accesibilidad |
| R17 | Interruptor positivo en CrossmixSettingsScreen y PreferenceKeys | Activar, desactivar y volver a abrir con CrossMix seleccionado en claro. Prueba de todos los modos y duración | Reinicio y efecto audible entre pistas |
| R18 | Tres ilustraciones en OpusLabArt y tarjetas compactas de Audio Lab | Audio FX en claro y oscuro, Calidad y DAC desconectado en claro | Revisar las tres en dispositivo |
| R19 | Bloques y nueve diagramas en AudioFxScreen, FxDiagram, AudioLabKit y tarjetas | V27–V32 en ambos temas, preset Chill, rotación 0,08 → 0,30 Hz, reinicio y ReplayGain Álbum/Pista, Lento 0,85× y restablecimiento | Escucha, formatos, hardware y resto de combinaciones |

## R14 y entorno

En la base, desde Tus me gusta → Pista 16 → menú de canción, ambos accesos dejaron un tirador sin panel utilizable (baseTimer3 y baseSpeed). No se reprodujo el cierre del proceso ni se obtuvo una traza de excepción. Se corrigió el alojamiento de los paneles en la ventana. En IA6, con la reproducción en pausa, se abrieron los dos, se pasó de 30 a 31 minutos, se inició la cuenta, se pausó, se canceló, se cambió la velocidad a 1,30× y el tono a 1,15× y se restauraron a 1,00×. Se volvió al menú sin cierre. No se verificaron la expiración o el efecto audible. Arranque lento con avisos de falta de respuesta en la base, IA6 y la interfaz de Android. Se recuperó esperando, también con el APK final (ia6FinalANR → ia6FinalHome).

## Entrega y continuación

Se conserva el identificador de pruebas `app.opus.experimental.debug`, versión 1.0.0-dev.7 (1007). La actualización de prueba dev.6 → dev.7 conservó el archivo de preferencias y los recuentos de la biblioteca de ensayo (16 canciones, 16 favoritos y 3 eventos). Se respetan los recursos y los controles adicionales de OPUS, entre ellos la navegación, el minirreproductor y más presets al deslizar. El emulador carece de salida de audio y de isla dinámica. Las capturas de Audio FX no certifican equivalencia píxel a píxel.

Continuar en esta rama por la reproducción de R14 con logcat en el teléfono afectado, R04–R07 en hardware compatible y la columna de comprobaciones pendientes. No integrar ni cerrar sin autorización de Josias.

Compilación universal, Kotlin ARM64 y 63 pruebas seleccionadas superadas. El APK de `28c2a1a` volvió a instalarse sobre la primera candidata de IA6 con `adb install -r`. Se conservaron preferencias y recuentos. Verificados certificado experimental, integridad ZIP, alineación y descarga directa, parcial y reanudada desde el servidor del entorno. SHA-256 del APK `1af4411661fb1b6ceda663f1a1d409ebfe1e9c9862e2b63d63aea879af02110e`.
