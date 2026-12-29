# IA5 · Revisión posterior a IA6

- Rama `feat/ia5-revision-post-ia6-r01-r17` desde `18185ab9a7c2c17476707d7a402263530666501d`. Incluye el código del APK de IA6 (`56720bf90d05b7fb8799cabf11aa559ada71d75a`, rama `feat/ia5-post-ia6-r01-r19`). Sin integración en main.
- R01–03 implementados en MusicService, MetrolistWidgetManager, OpusPlayerPresentation y QueueScreen. El sistema puede sustituir la disposición externa de Media3.
- R04–06 en SetupWizardScreen, onboarding, AppLanguageSheet, EditProfileSheet y LibraryImportProviders. Dos rutas locales reales en la entrada. Sin autenticación nueva.
- R07–10 en ProfileCover, ProfileMorph, UserProfilePage, SleepTimerSheet, PlaylistDetail, ArtistItemsScreen y ArtistScreen.
- R11–16 en gesture, SettingsCatalog, MainActivity y PlaylistModeBar. OPUS Tipográfico. Contorno permanece como alias válido para instalaciones previas. Sin cambios en los motores de desenfoque.
- R17 en YouTube, SearchSummaryPage, SearchAudience y OnlineSearchResult. El desempate requiere cifras etiquetadas. En métricas distintas solo se compara el orden de magnitud. Sin evidencia se conserva el orden de origen y se excluyen los secundarios de la sección principal. Las demás secciones no tienen umbral.
- Pruebas nuevas en Ia5RevisionTest. Comprobaciones estáticas R01–17 y git diff --check correctas. Primera compilación interrumpida por referencias a la nueva API de búsqueda e importación de LabColors, corregidas para la siguiente ejecución.
- Reanudación durante la verificación en /workspace/scratch/r17. Revisar build2.log y device.log antes de repetir tareas. Emulador Android 11 sin KVM. Falta validar el reemplazo sobre IA6, conexión física, launcher, interfaz multimedia del SO, audio y vidrio con aceleración.
- La firma local de IA5 no coincide con el certificado experimental de IA6. Para instalar encima hace falta firmar en el entorno de IA6 con certificado SHA-256 `65200d762a405444052f9fca26c61a3aa181212a73e5e74a2ab48d6574a87355`. Conservar el paquete `com.mochyy.mochymusic.debug`. No distribuir la firma local como actualización.
