# OPUS · Contraste de controles y búsqueda interna

Esta ampliación continúa la auditoría en `audit/ia6-contraste-traducciones` desde [ebce58c](https://github.com/josiwav/OPUS/commit/ebce58c99d9cdec168f25c9be24f437a1bfbd308). Se corrigieron controles y resultados de búsqueda, con especial atención a las superficies claras. Se conservaron los colores de acento, la transición al desplazar, el buscador general, las rutas y las acciones de cada menú.

**Alcance de la evidencia.** Se revisaron fuentes, componentes compartidos, valores de tema compilados y funciones de búsqueda. No se ejecutó una sesión interactiva en Android con este candidato. La tabla de archivos y las mediciones no acreditan una visita manual a cada pantalla.

## Antes y después

![Muestras calculadas para ambos temas](muestras/interaccion.svg)

Las [196 comparaciones](interaccion-colores.tsv) incluyen los colores anterior y actual del fondo y del elemento, la razón de contraste y el criterio aplicado. Se evaluaron 108 casos de texto con un mínimo de 4,5 a 1 y 63 de controles con un mínimo de 3 a 1. Antes, 52 combinaciones claras y 28 oscuras quedaban por debajo del umbral. Después lo alcanzan las 85 claras y las 86 oscuras evaluadas. Hay casos repetidos cuando las pantallas comparten componentes. No son 80 defectos independientes.

Otros 25 casos quedan documentados por separado. Son 12 muestras decorativas, 10 estados deshabilitados y 3 muestras de acento. En particular, el acento original ofrece 1,47 a 1 en el borde enfocado del índice de Configuración y 1,70 a 1 sobre la tarjeta clara. Se preservó por indicación expresa. No se certifica conformidad general con WCAG.

| Caso | Tema | Antes | Ahora |
|---|---|---:|---:|
| Acción rápida de canción, álbum o lista contra la hoja del menú | Claro | 1,23 | 4,38 |
| Nombre de lista en Añadir a lista | Claro | 1,03 | 20,46 |
| Casilla vacía en Añadir música | Claro | 1,01 | 4,38 |
| Texto de ejemplo al buscar idioma de letras | Claro | 2,74 | 7,17 |
| Categoría de un resultado de Configuración | Claro | 4,02 | 4,60 |
| Selección en el editor del reproductor | Oscuro | 4,21 | 14,89 |
| Texto de ejemplo de una colección sobre portada blanca | Oscuro | 4,16 | 4,77 |
| Borde en reposo de esa colección | Oscuro | Sin borde | 3,37 |

Se obtuvieron colores de los dos temas mediante `ProvideOpusColors` en la JVM, con Compose sin nodos visuales y sustitutos para el registro y las trazas de Android. Se combinaron con los colores y transparencias de los sitios de uso. Se calculó la luminancia relativa sRGB de las capas compuestas y se redondeó la razón a dos decimales. En una fila de borde, un 1,00 anterior indica que no existía un trazo diferenciado de su relleno. La muestra no mide la legibilidad de todo el botón. Para las colecciones se modelaron fondos blancos y negros bajo la barra al 78 % de opacidad. Se conservaron la distribución y la transparencia de la barra.

## Cobertura de código

El análisis estático recorrió 1.826 archivos Kotlin, Java y XML de diseño, menús, colores y configuración fuera de pruebas. El [inventario](interaccion-archivos.tsv) identifica 953 archivos con coincidencias o recursos de interfaz, 544 con indicios de interacción y 67 con posibles campos de entrada. Los contadores describen coincidencias léxicas. Una función reutilizada, un comentario o el nombre de un parámetro pueden producir coincidencias. También puede haber componentes dinámicos sin coincidencias.

| Área | Archivos del inventario | Con campos | Modificados directamente |
|---|---:|---:|---:|
| Configuración y sus subcarpetas | 87 | 19 | 23 |
| Menús de contenido | 28 | 5 | 9 |
| Menús del reproductor | 14 | 3 | 8 |
| Información del reproductor | 9 | 0 | 4 |
| Biblioteca | 32 | 4 | 2 |
| Listas | 9 | 5 | 2 |
| Componentes compartidos | 124 | 8 | 8 |
| Gestos | 9 | 1 | 0 |
| Audio Lab y ecualizador | 37 | 3 | 3 |
| Dispositivos | 9 | 2 | 4 |

La tabla resume áreas seleccionadas. En Configuración también se rastrearon los dos archivos fuera del inventario automático. `DevSpaceData.kt` gestiona datos y `ModuleSignInSheet.kt` delega la interfaz en `BrowserSignInSheet.kt`. Se mantuvieron los accesos a proveedores. El contenido servido por terceros dentro de una vista web queda fuera de las mediciones.

### Correcciones por interfaz

| Interfaz o control | Hallazgo y acción |
|---|---|
| Canciones y opciones del reproductor | Las acciones rápidas se confundían con la hoja. Se delimitó cada botón separado y se reforzaron los divisores de los paneles. Favorito, añadir y descargar conservan sus acciones y posiciones. |
| Álbumes y playlists locales y de YouTube | Se aplicó el mismo contorno independiente a reproducir y aleatorio mediante las filas compartidas. Se mantuvieron sus dimensiones. |
| Artistas, selección múltiple, vídeo y opciones agrupadas | Se reforzaron el perímetro exterior y las divisiones de grupo sin convertir las filas agrupadas en botones independientes. |
| Añadir a lista, añadir música y biblioteca | Se sustituyeron blancos fijos sobre hojas claras en títulos, recuentos y estados vacíos. Las casillas vacías y seleccionadas se distinguen en los dos temas. |
| Edición de canciones | Se corrigieron título, artista, portada, búsqueda, archivo de letra y elección de vídeo con colores propios de la superficie. |
| Información de reproducción y selección de fuente | Se distinguieron iconos, etiquetas y controles de selección. Se conservó el funcionamiento de las fuentes. |
| Letras, temporizador, compartir, resumen y actualización | Se corrigieron textos auxiliares, límites, indicadores y tramos de controles que se perdían sobre fondos claros. |
| Índice de Configuración y Biblioteca | Se separó el campo de su fondo y se mantuvo el contorno oscuro al escribir. Se corrigió la categoría secundaria del resultado. El foco claro mantiene el color de cada destino, incluida la paleta neutra de Biblioteca. |
| Comportamiento, reproducción, pantalla de reproducción y gestos | Se aplicó el cambio al buscador compartido de submenús. El texto de ejemplo y el borde en reposo usan los colores del tema. |
| Idioma, descargas, colecciones y Auto EQ | Se distinguieron los campos y el botón de cierre. Se ajustó la búsqueda en colecciones sobre portadas y se comprobó la diferencia entre el borde normal y el enfocado. |
| Módulos | Se revisaron búsqueda en tienda, páginas internas, pruebas y ajustes, entrada de servidores, avisos, actualizaciones y errores. La bienvenida dejó de imponer un fondo oscuro bajo texto oscuro. |
| Integraciones y red | Se corrigieron las superficies o estados de Discord, cierre de sesión de Spotify, servicios de registro de escuchas, WebDAV, restauración, proxy e importación. |
| Dispositivos, almacenamiento y Audio Lab | Se ajustaron campos de emparejamiento, códigos, indicadores de almacenamiento, selectores y hojas relacionadas con ajustes de audio. |
| Editor del reproductor | Se corrigieron texto, iconos, vistas previas, pistas de progreso, estado seleccionado, etiquetas y botón de cierre. Se mantuvieron los colores de reproducción fuera de las vistas previas. |

## Traducciones y funcionamiento de los buscadores

El índice contenía títulos que salían en inglés aunque la pantalla de destino ya tuviera un recurso traducido. Se vincularon **26 títulos y dos categorías** con recursos existentes. También los utiliza el buscador de configuración de módulos. Se mantienen identificadores, términos ingleses de búsqueda y nombres de productos. Por ejemplo, «Dark theme» aparece como «Tema oscuro», «Manage downloads» como «Gestionar descargas» y «Blend skips» como «Mezclar al cambiar de canción». Se conserva «Reverb». El destino de «Provider order» usa el encabezado «Proveedor» en Calidad de audio.

- [Índice español antes y después, con sus rutas](interaccion-indice-es.tsv).
- [Los 28 enlaces de recursos por idioma y su procedencia](interaccion-traducciones.tsv).

En los 56 catálogos, las 1.568 combinaciones de los 28 enlaces incluyen 496 valores del catálogo propio, 31 del idioma padre y 1.041 procedentes de la base inglesa según el análisis del XML. Esto último indica falta de un recurso específico y puede incluir términos iguales en ambos idiomas. En español, 27 tienen recurso propio y «Experimental» conserva la grafía de la base. Se usó el idioma padre para es-US, pt-BR, bn-IN y en-CA. Las reglas de selección de recursos del dispositivo pueden variar. No se validó lingüísticamente cada traducción de cada idioma.

## Pruebas y continuidad

| Comprobación | Resultado |
|---|---|
| Gradle sin empaquetar | `:app:compileArm64FossDebugKotlin` y `:app:testArm64FossDebugUnitTest` completadas. Pasaron las 617 pruebas de 110 clases, sin omisiones ni errores. [Detalle de las pruebas unitarias](interaccion-pruebas.tsv). |
| Contraste y regresiones | `InkContrastTest` incluye los campos y menús, las filas seleccionadas del editor y la barra de colecciones sobre 256 fondos grises. |
| Transición y acento | La función compilada coincidió con la curva original de `0e5c025` en 6.070 colores. Ambos temas conservaron `#65B9F2`. Sin medición de fotogramas ni tiempos de animación. |
| Búsqueda en Configuración | `SettingsCatalogTest` exige un recurso para los títulos y categorías salvo nombres propios. La función `searchSettings` se probó localmente con las 104 entradas y 10 categorías del catálogo. |
| Filtros internos | Se probaron siete consultas sobre una fila de ajustes y seis sobre datos de prueba de Biblioteca, incluidas coincidencias parciales, mayúsculas, recuentos máximos y consultas sin coincidencias. |
| Selector de idiomas | 15.680 comprobaciones de `languageOptions`, normalización y coincidencia. Se probaron 56 idiomas en 56 configuraciones de presentación por nombre nativo, inglés, localizado, etiqueta y una consulta sin coincidencias. |

Para la búsqueda se ejecutó la lógica Kotlin compilada con un sustituto de `Context.getString` alimentado por XML. Pasaron 17.640 consultas en 56 catálogos. Se ensayaron los títulos visibles, las categorías, los identificadores originales y tres consultas de control por catálogo. En la comparación de las 104 entradas se conservaron las rutas e identificadores. En español cambiaron 25 títulos visibles y una categoría. Los títulos sin recurso bajaron de 36 a 10 y corresponden a nombres propios como AutoEQ, Dolby Atmos y YouTube Music. Las entradas con categoría sin recurso bajaron de nueve a cero. Se utilizaron datos de prueba para Biblioteca y submenús. Estas pruebas no abren las rutas ni activan acciones en una cuenta.

### Cambios y trazabilidad

Los [cambios acumulados de esta ampliación](https://github.com/josiwav/OPUS/compare/ebce58c99d9cdec168f25c9be24f437a1bfbd308...f0e9d8592224f9813f07d505a3113fabdd35c8ad) afectan a 70 archivos de aplicación y dos de pruebas. El inventario marca las modificaciones directas. Los enlaces incluyen los cambios línea por línea.

- [84085b6](https://github.com/josiwav/OPUS/commit/84085b64dcf97715e936f7ffb658e378f9ef2a7e) Menús, tarjetas, campos, buscadores y controles.
- [caad304](https://github.com/josiwav/OPUS/commit/caad30423cf3c3523172ed15ab613148bf7130ac) Biblioteca, editor y previsualizaciones.
- [8d7e471](https://github.com/josiwav/OPUS/commit/8d7e47175fdd73e4b8dd93d2f4cb7a71da6c98c2) Recursos del índice de Configuración.
- [f0e9d85](https://github.com/josiwav/OPUS/commit/f0e9d8592224f9813f07d505a3113fabdd35c8ad) Búsqueda sobre portadas y prueba de contraste.

### Validación pendiente

1. En Android, comprobar foco, teclado, borrado, selección, pulsaciones y navegación de cada resultado. Verificar el tamaño real del texto y el recorte al subir la escala de fuente.
2. Abrir las hojas de canción, álbum, artista y lista con contenido real, descargas, selección múltiple, acciones deshabilitadas y vídeo. Contrastar los estados sobre portadas, animaciones y fondos cambiantes.
3. Recorrer en dispositivo ambos temas con Liquid Glass normal, en rendimiento y desactivado. Los fondos personalizados, los módulos externos, TV, widgets y Vintage no tienen una comprobación visual exhaustiva en esta ampliación.
4. Revisar los textos heredados del inglés con hablantes de cada idioma. Se conservan los pendientes de la [auditoría anterior](README.md) salvo los cambios descritos aquí.

No se generó un APK, no se publicó una versión y no se integró la rama en `main`.
