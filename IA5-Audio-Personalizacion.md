# IA5 · Audio y personalización R01–R05

Rama experimental `feat/ia5-audio-personalizacion-r01-r05` desde OPUS `fcad93e8e15eeffb7419f2212df86a0c7b31f003`. Referencia [TeamBitChord/BitChord](https://github.com/TeamBitChord/BitChord/tree/7709344e7a1210945693155a7d61649e04b7bb0e), commit `7709344e7a1210945693155a7d61649e04b7bb0e`. Sin cambios de versión, servicios externos, firma de producción, datos o esquemas.

## Atribución y continuidad

- R01. Se conserva el audio de OPUS. StreamFacts diferencia E-AC-3 JOC de E-AC-3 y AC-4. NerdStats.isDolbyAtmosMime de BitChord también acepta los dos últimos. Los procesadores de espacialización no demuestran por sí mismos reproducción de objetos. Faltan una fuente JOC autorizada y hardware compatible. Sin ganador en fidelidad.
- R02. Se conserva el audio de OPUS. PassPcm y BitPerfectPcm coincidieron con el PCM esperado en las seis conversiones de prueba de igual o mayor profundidad. Se mantiene el aviso LGPL-3.0 de la adaptación preexistente de Mornye y BitChord. No se certifica el DAC. No se incorporaron componentes de audio.
- R03. Trazado de TeamBitChord, GPL-3.0, tomado de `sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/icons/BitChordIcons.kt`, símbolo Shuffle, y sus recursos Android `app/src/main/res/drawable/ic_notification_shuffle{,_off}.xml`. Se conservó la opacidad de sesión de OPUS y se llevó el trazado al catálogo de Vintage. No se usó SF Symbols.
- R04. Adaptación visual de TeamBitChord, GPL-3.0, basada en `sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/NowPlayingScreen.kt` y `ui/graphics/FadeCurve.kt` del mismo módulo. Estilo Inmersivo en PlayerStyle, PlayerSelector, StudioPreviews y BottomSheetPlayer. Fondo, transporte y barra independientes. La portada llega al borde y se funde en el 42 % inferior con la máscara de MorphingCover.
- R05. Adaptación visual de TeamBitChord, GPL-3.0, basada en `app/src/main/java/com/music/bitchord/ui/screens/DetailScreen.kt` y AppSettings.fullBleedDetailArtwork. Preferencia independiente en GestureScreen y SettingsCatalog. PlaylistDetailScaffold conserva el tono extraído sin animarlo con el desplazamiento. PlaylistHeader coloca la portada en el mismo elemento de lista. Las pantallas de artistas no habilitan la opción. Se conserva el mecanismo original de separadores.

Las adaptaciones se distribuyen con la licencia GPL-3.0 de OPUS. El código de referencia de BitChord y la licencia están en el enlace anterior. Antes de integrar, comprobar los cambios posteriores de IA6, preservar los separadores sobre fondo puro y esperar la autorización de Josias. No publicar.

## Verificación del candidato

- ARM64 FOSS Debug, paquete com.mochyy.mochymusic.debug, versión experimental 1.0.0-dev.1 (1000), SHA-256 f18fe251141ff51c2382ee076e514f1d805ce1dd66dfbed4f04be39140ef418a. Integridad y firma v2 verificadas. Mismo certificado que el candidato IA5 R01–R17.
- Pasaron 93 pruebas JVM seleccionadas, incluidas cinco nuevas de formatos, preferencias, selector, disposición y opciones de proveedor. Verificados el trazado de 16 puntos, las rutas de colección y los siete archivos de recursos del ajuste.
- En el banco de componentes se compararon 744.600 muestras por convertidor y los efectos de espacialización PCM. No se midieron los altavoces, la decodificación de objetos Atmos ni la salida física del DAC.
- Faltan la revisión personal del ARM64 y la autorización de integración. Revisar la lectura de la cabecera y la continuidad al desplazarse en el teléfono de destino.
- Audio Lab muestra primero el interruptor envolvente, el límite de calidad de la red activa y las elecciones de mezcla o calidad que ofrece cada proveedor compatible. La preferencia no certifica el formato. Personalización conserva los apartados separados. No se cambió el motor de audio.
- Verificados en el APK los cinco trazados de aleatorio, los seis textos nuevos en siete configuraciones de idioma y la presencia de las claves de personalización. Android 11 x86_64 sin aceleración perdió el servicio de red y abortó la instalación de la variante de prueba previa a los accesos de audio. Las interacciones, la actualización instalada y la persistencia en el teléfono siguen pendientes.
