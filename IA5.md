# IA5 · revisión posterior a IA6
Base de GitHub `1b742a34b7190ac7373b1f88f86f7a13895cf57f`. Rama `feat/ia5-post-ia6-r01-r19`. El último commit de implementación se identifica con `git log -1 --format=%H -- app/src`. Sin cambios de identidad, versión, CI, esquema ni publicación.

|ID|Estado y ubicación principal|Validación que falta en interfaz|
|---|---|---|
|R01|Implementado. PlayerActionMenu aloja los paneles de SongMenuPlaybackControls junto al menú. Antes no había marco emergente en esa ruta. Biblioteca conserva PopupSheet.|Abrir, ajustar y cancelar con la canción en marcha y en pausa.|
|R02|Implementado. ActiveRouteNotice ya no caduca a los 3,6 s.|Conectar, cambiar y desconectar un dispositivo real.|
|R03|Implementado. LibraryGenreScreen guarda el selector por género. Reproducir aplica initialShuffle a ListQueue.|Alternar sin afectar la cola, volver y reproducir en ambos órdenes.|
|R04|Implementado. SongInfoRow y QueueScreen excluyen solo favorito y opciones. Letras conserva el tratamiento.|Comparar tres modos y acciones.|
|R05|Implementado. BackPill toma la esquina efectiva y el margen de la miniatura.|Desplazar y probar varios radios con álbum, lista y artista.|
|R06|Implementado. MorphingCover desplaza 4 dp la portada y el texto. No mueve los controles.|Comprobar títulos largos.|
|R07|Implementado. AppNavigation permite el indicador sin módulo. NavPill y GlassSelectionPill comparten NavBarShape.|Navegar por las cuatro pestañas con y sin cristal.|
|R08|Implementado. LibraryCollection y LibraryCollectionPresentation reutilizan controlGlass en Buscar y vista.|Inspeccionar el efecto y el cambio de vista.|
|R09|Implementado. HomeArtwork comparte el borde de Inicio según tema. Items, HomeCards, búsqueda, Biblioteca, artistas, vídeo, colecciones, menús, cola, carátula móvil y letras conservan sus formas.|Contrastar radios y formatos con Inicio.|
|R10|Implementado. LibraryCollection crea filas de tres para playlists sin destacar ninguna. Pulsación larga abre el menú.|Probar crear, importar, buscar, abrir y mantener pulsado.|
|R11|Implementado. ArtistScreen usa filas compactas en canciones top. Separador desde el título.|Confirmar alineación y espectro activo.|
|R12|Implementado. OnlineSearchResult omite solo el encabezado principal repetido tras la tarjeta.|Verificar resultados reales del proveedor.|
|R13|Implementado. SearchCategoryRow resta el margen interior al radio exterior en Buscar y Biblioteca.|Comparar centro y extremos.|
|R14|Implementado. LibraryLocalTab presenta tres botones y centra el separador. Conserva permisos y contador.|Probar con y sin acceso a archivos.|
|R15|Implementado. SearchCardShape y su radio se comparten en Ajustes, subpantallas, idioma, descargas, módulos y AutoEQ.|Contrastar foco, consulta y limpieza.|
|R16|Implementado. OpusPlaybackInfo enlaza posición y EQ por separado. El origen no tiene acción.|Probar los tres tramos y el regreso.|
|R17|Implementado. OpusLyricsHeader y LyricsScreen amplían portada y desvanecen el crédito superior tras 5 s. LyricsSourceFooter conserva el proveedor y los enlaces de obra y autor de Unison.|Medir al volver y con diferentes proveedores.|
|R18|Implementado. DeviceOutputSheet agrupa salidas y controles, usa la portada de la pista y conserva volumen, vinculación y rutas existentes.|Cambiar de pista, salida y volumen.|
|R19|Implementado. ProfileScreen y ProfileCover usan la foto en vez de Me gusta. Se mantienen vinilo, logo y accesos.|Comparar con y sin foto y abrir ambos destinos.|

## Continuidad
Comprobación inicial de diferencias correcta. Corregida referencia fuera de ámbito en SheetSearchLauncher. En curso Gradle ARM64 y x86_64 FOSS Debug, pruebas Ia5Test, Ia6Test, LiquidModeTest y GlassParityTest. AVD Android 11 sin KVM. No confundir compilación con aceptación visual. Próximo paso, verificar el APK y documentar la ejecución real. Para la matriz completa se necesita Android 13 o posterior con aceleración gráfica, ambos temas, Glass desactivado, rendimiento y normal.
