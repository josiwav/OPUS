# OPUS · IA6

Base `512dff3`. Rama `codex/ia6-r01-r19`. Para obtener la lista exacta de archivos usar `git diff --name-only 512dff3 HEAD`.

Implementación en validación

- R01–04 en PreferenceKeys, Artwork, Items, vistas de canciones, SwipeActions y SwipePreview, SettingsGroup, SettingsAppearance, TopFadeBlur y GlassKit.
- R05–07 en MusicService, BottomSheetPlayer, SongInfoRow y OpusPlayerPresentation. Falta probar en HyperOS, Android 12+ y con salidas físicas.
- R08–12 en LibraryCollection, AlbumScreen y menús, TopPicksShelf, ProfileCover, ProfileScreen y ModuleScreen.
- R13–15 en ajustes, reproductor, traducciones, PopupSheet, SongMenuActions y StorageScreen. El menú monta los paneles fuera del elemento con altura ilimitada de LazyColumn.
- R16–19 en AudioLabKit, AudioPassScreen, EqualizerScreen, CrossmixSettingsScreen, AudioLabPage, OpusLabArt, FxDiagram y componentes de Audio FX. Sin cambios de DSP.

Base compilada. La primera compilación IA6 detectó cuatro coordenadas enteras en FxDiagram, corregidas. Continúa en la compilación universal y arm64, pruebas Ia6Test y regresión, reproducción de R14 y comparación visual en OpusUI. Pendiente validar la firma y entregar. Sin integración.
