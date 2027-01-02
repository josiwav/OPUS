# OPUS · Auditoría de contraste y traducciones

## Ampliación de controles y búsqueda interna

El [informe de interacción](INTERACCION.md) recoge las correcciones posteriores en menús de contenido, controles, Configuración y buscadores internos. Incluye las mediciones de ambos temas, las etiquetas localizadas del índice, el resultado de las 617 pruebas y los límites de la verificación.

## Corrección posterior a la auditoría

El [cambio 4766639](https://github.com/josiwav/OPUS/commit/476663934f48afccb0b40d521ee7f18f7b767709) sustituye los ajustes de acento y transición de la primera entrega. El enlace al commit incluye el detalle por archivo. Las mediciones del informe inicial se conservan como historial.

![Comparación de colores de la transición, las tarjetas y los controles](muestras/ajuste.svg)

### Transición y acento

Se recuperaron la curva gradual, la opacidad del texto secundario y la selección del acento de reproducción de `0e5c025`. Se comparó el resultado de la función compilada con la curva original en los 256 grises y los 5.814 colores no grises de una cuadrícula RGB con pasos de 15. La versión de la auditoría difería en 681 fondos. La corregida coincide en los 6.070. Es una comparación de colores, sin medición del tiempo de animación en pantalla.

El acento principal vuelve a verse como `#65B9F2` en ambos temas en los controles restaurados. La canción activa vuelve a usar el color elegido sin adaptarlo al fondo. Se respetaron las excepciones que ya existían en la base, incluida la paleta neutra de Biblioteca. La transición y el acento pueden tener menos contraste en determinados fondos. Las cifras de contraste de estos dos elementos del informe inicial ya no describen el código actual.

### Modo claro

Los cambios afectan a las superficies neutras de ajustes, perfil, Audio Lab, introducción, búsqueda, biblioteca, integraciones, módulos, menús y controles multimedia. Se conservaron los colores de los fondos que intervienen en el desplazamiento. En Estadísticas, el selector de periodo mantenía fondos oscuros detrás de texto negro.

| Comparación de colores | Antes | Ahora |
|---|---:|---:|
| Tarjeta de ajustes sobre blanco | 1,12 | 1,26 |
| Tarjeta de opciones sobre blanco | 1,08 | 1,26 |
| Botón Volver de ajustes sin cristal sobre blanco | 1,12 | 1,46 |
| Campo interior frente a tarjeta de ajustes | 1,04 | 1,26 |
| Separador frente a tarjeta de ajustes | 1,13 | 1,53 |
| Tramo inactivo de volumen sobre blanco | 1,12 | 4,49 |
| Texto negro en periodo seleccionado | 2,37 | 14,41 |
| Texto negro en periodo sin seleccionar | 1,46 | 16,65 |
| Texto negro en Listo | 3,66 | 14,41 |

Las razones se calcularon con la luminancia de Compose sobre colores sólidos. La separación de las tarjetas es visual y no implica que todas las superficies alcancen 3 a 1. Los contornos de control comprobados con `#707786` dan al menos 3,08 frente a los rellenos probados.

### Español y pruebas

La etiqueta del efecto y el preset conservan «Tape Stop». Se eliminó «paradas de cinta» de la descripción de efectos de DJ de Crossmix. Se analizaron los XML de español y se verificaron la etiqueta y la descripción.

La compilación de Kotlin y las pruebas `:app:testArm64FossDebugUnitTest` terminaron correctamente. Se ejecutaron 613 pruebas en 109 clases sin fallos, errores ni omisiones. Se verificaron la curva y los colores en ambos temas, además de las pruebas existentes de portadas y cristal. Se mantiene el aviso previo de 26 recursos sin valor predeterminado. No se generó ningún APK. Queda pendiente comprobar en Android las pantallas completas, el desplazamiento y la composición de las transparencias sobre contenido real.

## Informe inicial de la auditoría

**Estado parcial.** Se corrigieron problemas de contraste y localización en la rama `audit/ia6-contraste-traducciones`. La revisión visual completa en Android y la validación lingüística de todas las interfaces siguen pendientes.

| Referencia | Valor |
|---|---|
| Base consultada en GitHub | [0e5c02576fcb95490ea5aa6d4146e1dd61ad53bb](https://github.com/josiwav/OPUS/commit/0e5c02576fcb95490ea5aa6d4146e1dd61ad53bb) |
| Código sometido a pruebas finales | [2c83b6a3f9ba8546189a64c73ff00eec22386ca5](https://github.com/josiwav/OPUS/commit/2c83b6a3f9ba8546189a64c73ff00eec22386ca5) |
| Diferencias de código | [Base y candidato](https://github.com/josiwav/OPUS/compare/0e5c02576fcb95490ea5aa6d4146e1dd61ad53bb...2c83b6a3f9ba8546189a64c73ff00eec22386ca5) |
| Entrega | Código y documentación en la rama de auditoría. Sin APK nuevo, publicación ni integración en main |

## Cobertura y método

El barrido buscó componentes y rutas a partir de los archivos de producción bajo `src` en el repositorio. La detección usó patrones en Kotlin, Java y XML. Los recursos de valores se comprobaron por separado. Se excluyeron tests y fuentes generadas. El catálogo de textos incluye cadenas, plurales y listas traducibles del módulo Android. El inventario también separa Vintage, los widgets, TV y las interfaces externas cuando aparecen en el árbol de fuentes. Las cifras son recuentos estáticos.

| Comprobación | Alcance comprobado | Límite |
|---|---:|---|
| Archivos de producción examinados fuera de valores | 2.343 | 812 con indicios de interfaz. Un archivo puede servir a muchas pantallas |
| Funciones con anotación de composición detectadas | 2.867 antes, 2.872 después | El recuento incluye componentes auxiliares y omite firmas que el patrón no reconoce |
| Coincidencias en la versión final | 130 de rutas, 6.665 de color, 910 de literales, 1.173 de espacio | Incluyen posibles falsos positivos. Las coincidencias no acreditan un error |
| Configuraciones de idioma y región | 56 | Se comprobaron los catálogos y la estructura. No hubo revisión por hablantes nativos en todos los idiomas |
| XML de valores principales | 971 | AAPT2 compiló estos archivos. La variante de depuración tiene además una sustitución del nombre de la app |
| Colores | 2.369 pares iniciales y 52.326 con fondos de color | Funciones JVM y valores tomados de los componentes. Sin capturas Android del candidato |
| Pestañas | 4.032 combinaciones de ancho, idioma, escala y fuente | Estimación previa y medición en Android 11 con StaticLayout, fuera de Compose |
| Pantallas recorridas visualmente en el candidato | 0 | Tampoco se probaron pulsaciones, reproducción, cuentas reales, scroll físico ni dispositivos externos |

[Áreas y recuentos](areas.tsv) · [Archivos modificados](archivos.tsv) · [Datos por idioma](idiomas.tsv) · [Resultados unitarios](pruebas-final.tsv) · [Mediciones de color](contraste.tsv)

## R01 · Hallazgos y correcciones

Se empleó la razón de luminancia relativa de WCAG. Para el texto normal se tomó 4,5 a 1 y para indicadores esenciales, 3 a 1. En los pares con transparencia se calculó el color compuesto. Las pruebas de color se ejecutaron sobre combinaciones concretas de la paleta, 256 fondos grises y una segunda matriz de colores. El azul de marca permanece como fondo y como color principal del esquema. El color que se usa para leer o identificar un estado se ajusta cuando lo necesita.

| Problema detectado | Corrección aplicada | Evidencia anterior → posterior |
|---|---|---|
| El azul de acento apenas se distinguía sobre blanco o gris muy claro | Se aplicó el acento legible a navegación, títulos, enlaces, acciones de diálogo, búsqueda, preferencias, foco y selección en formularios | Sobre blanco, 2,15 → 5,11. En panel claro, 1,93 → 4,58. El panel oscuro conserva 7,92 |
| Los estados activos de menús, cola, repetición, favoritos, compartir, video y temporizador dependían del azul sin ajustar | Se utilizó el color legible del panel para las marcas y etiquetas. Se conservaron los rellenos de botones donde el contenido ya contrastaba | La matriz prueba el acento sobre negro, blanco y cuatro superficies de la aplicación |
| La canción activa podía perderse con un acento elegido por el usuario | La tinta de reproducción considera el fondo de portada que proporcionan las colecciones y usa el panel cuando falta. Se reutilizó en los títulos activos, las letras y la cola de estilos | En 1.536 combinaciones de seis colores y 256 grises había 1.020 bajo 4,5. Resultado final, 0 en esta matriz |
| En artistas, álbumes y listas, la interpolación podía mezclar texto y fondo de igual luminosidad | Se mantuvo el progreso del fondo y se limitaron los tonos de texto cerca del cambio de polaridad. La primera corrección invertía brevemente el sentido. Se corrigió y se añadió una prueba de monotonía | Sobre #747474, 1,17 → 4,60. Mínimo final de los 256 fondos, 4,53. El paso de tinta clara a oscura es perceptible en el umbral |
| Los textos secundarios de portada perdían contraste al aplicar transparencia | Se mide el resultado de componer las opacidades 0,78 y 0,82 sobre el fondo comunicado por el desplazamiento | 34 y 26 niveles bajo 4,5 respectivamente. Ambos grupos terminaron en 0 |
| En ajustes, el punto de los interruptores apagados era blanco sobre una pista clara. Algunas pistas personalizadas mantenían un punto blanco | El punto apagado usa el color de contenido del tema. El activo elige su tinta según la pista. Se reforzó el borde de estado | Punto apagado en el panel claro, 1,37 → 15,37. Se probaron cinco pistas por esquema |
| En módulos, títulos, buscadores, cursores, acciones y filas multimedia utilizaban blanco fijo en tarjetas claras | Se aplicaron los colores primario y secundario de la superficie. Las acciones sobre un color personalizado sólido lo componen sobre la tarjeta al elegir la tinta | Título sobre panel claro, 1,12 → 18,82. Pista del buscador, 1,06 → 4,54 |
| El texto auxiliar de Mix It tenía poca opacidad | Se subió la opacidad del texto silenciado y de las etiquetas del conector | Sobre #23232B, 3,50 → 6,20 |
| La indicación de dirección TV, el campo vacío del estudio y los dígitos del temporizador eran demasiado oscuros | Se reforzaron los ejemplos vacíos, el separador y los dígitos con colores de contenido legibles | TV en negro, 2,48 → 7,37. Estudio en negro, 3,66 → 7,37. Temporizador en #0F0F12, 2,57 → 8,24 |
| Inicio, perfil, donaciones, navegador de módulos y TV contenían etiquetas tenues | Se incrementó la opacidad en los textos localizados por el barrido | Se comprobó el cambio de expresiones en el código. Queda la superposición sobre arte real |
| Vintage usaba un mínimo de 3 para parte del texto y algunas superficies elevadas quedaban por debajo de 4,5 | Se contrastaron la superficie sólida y la elevada. La paleta ajusta las tintas secundarias, terciarias y de selección. Las imágenes mantienen su tratamiento específico | Glass claro, 3,90 → 4,57. Glass oscuro elevado, 4,40 → 4,58. También se probaron Carbon y Custom |
| La marca de selección en la galería y las duraciones del widget inmersivo podían perderse sobre carátulas irregulares | Se reforzó el borde de selección y se adelantó la protección del fondo detrás de los tiempos. Se mantuvieron las áreas táctiles | Cambio comprobado en código. Falta la verificación en un lanzador Android |

De los 2.369 ejemplos, 1.120 quedaban inicialmente por debajo de 4,5 y ninguno en la matriz final. Son combinaciones de prueba, no 1.120 errores distintos. Se midieron los cambios de color con las funciones de Compose en la JVM, el cálculo previo de transición con su fórmula original y la paleta Vintage previa con las clases anteriores a su corrección. Los fondos elegidos para los ejemplos de controles son muestras explícitas. No se midió cada píxel de cada pantalla. Las fotografías, el desenfoque, el vidrio dinámico y los colores de módulos de terceros pueden arrojar otros resultados.

### Fondos de color

La ampliación cruzó 5.814 fondos RGB con tres estilos de texto y seis acentos. Se usaron pasos de 15 entre 0 y 255 en cada canal y se excluyeron los grises ya probados. Las medidas se refieren a colores uniformes.

| Prueba | Pares | Bajo 4,5 antes | Bajo 4,5 después | Mínimo final |
|---|---:|---:|---:|---:|
| Texto principal | 5.814 | 481 | 0 | 4,5077 |
| Texto secundario a 0,78 y 0,82 | 11.628 | 2.264 | 0 | 4,5600 |
| Seis acentos en reproducción | 34.884 | 32.616 | 0 | 4,5600 |

Entre ambas matrices se midieron 54.695 combinaciones. Había 36.481 por debajo del umbral de lectura y quedaron cero en las muestras. Las sombras y las texturas detrás de un texto, y las transiciones dibujadas en el dispositivo, requieren verificación visual.

## R02 · Hallazgos y correcciones

| Problema | Corrección y ejemplo |
|---|---|
| 140 valores o variantes vacíos con original no vacío | Se completaron las 140 posiciones. Incluían título, menús y gestos del tutorial, avisos, perfil, importar, pegar, detener, elegir idioma y pausa. El título en español pasó de vacío a «Tutorial» |
| El recuento de perfiles mostraba el nombre de la interfaz del ecualizador en alemán e italiano | En alemán, «Equalizer-Benutzeroberfläche» y el plural vacío pasaron a «%d Profil» y «%d Profile». En italiano se corrigieron el singular y la categoría de muchos |
| En persa faltaba el número en varios mensajes | Adelantar y retroceder conservan `%1$d`. El recuento de elementos mantiene `%d` |
| La ayuda en español para añadir archivos a un módulo omitía el destino y parte de las posibilidades | Se explican el ZIP y el enlace al archivo individual o comprimido. Se restituyó el argumento `%1$s` |
| Dos textos aparecían unidos o desplazados a la etiqueta vecina | Se corrigieron 273 recursos existentes identificados por el salto sobrante y se restauró el contexto de los textos contiguos. Se corrigieron también las copias de estos textos. En árabe `وقفة\nإضافة` pasó a `إيقاف مؤقت`. El contador del tutorial vuelve a contener solo el paso y la etiqueta |
| Varias instrucciones del tutorial confundían el reproductor con un jugador, la portada con una tapa y los paneles con hojas | Se revisaron el editor, gestos, menús y paneles. En español «Sostenga la tapa del reproductor» pasó a «Mantén pulsada la portada en el reproductor». «Acabado» pasó a «Finalizar» |
| La introducción mezclaba idiomas, tratamientos y textos truncados | Se revisaron mensajes de perfil, acceso, copia, importación, proveedor, sincronización, filtro de artistas, advertencias y tutorial. Se corrigieron textos residuales en hebreo, sueco y otras variantes |
| El error de carga del historial atribuía el fallo a un impago | Se sustituyó por una descripción directa en inglés, francés, turco, vietnamita y portugués de Brasil. El español tiene «No se pudieron cargar los commits». También se revisaron textos de limpieza de actualizaciones, volver y resumen |
| Los submenús y mensajes recientes tenían huecos en español | Se cubrieron fuentes, USB, importación, sincronización, perfiles, efectos, mezclador, Crossmix, Mix It, historial, diagnóstico, video, portadas animadas, letras, módulos, Discord, registro de escuchas, compartir, almacenamiento y resumen. En el compresor se usa «Relajación» para Release, sin confundirlo con una publicación |
| Faltaban reproducción, búsqueda, acciones de cola, descargas y ajustes en varios idiomas | Se añadieron traducciones directas y se reutilizaron equivalencias locales de la misma etiqueta. Se revisaron expresiones ambiguas y se conservaron los marcadores y nombres de servicio. Las 36 claves con al menos ocho referencias directas, excluido el nombre de OPUS, tienen cobertura por idioma con herencia |
| Vintage tenía un catálogo separado | Se enlazaron 182 etiquetas adicionales a recursos Android. Se usan plurales del sistema para recuentos de canciones, álbumes, artistas, listas, minutos y segundos cuando corresponde. Se mantiene la prioridad de los textos propios en español |
| Los widgets seleccionaban español o inglés en código | Se extrajeron los 16 nombres de diseño, el anclaje, las instrucciones, la descarga y la cola vacía. Se localizan también las fuentes y el estado de reproducción. Se cambió la descripción accesible de la acción de favorito en widgets y artista para indicar la acción real |
| La cabecera del recibo y la pestaña Biblioteca omitían el idioma actual en algunos casos | El total usa un recurso y mayúsculas de la configuración activa. Biblioteca tiene traducción en todas las variantes con su herencia |
| Los nombres largos de las pestañas podían recortarse | Se admiten dos líneas centradas y ajuste entre 10 y 11 sp. Se ajustaron las etiquetas en neerlandés y filipino. Se preservaron iconos y destinos |
| En el plural de importar canciones aparecía también el título del paso siguiente en 22 idiomas | Se revisaron 42 recursos. En francés «Importer des chansons %d\nConfiguration» pasó a «Importer %d titres». Se corrigieron concordancia, orden y categorías, incluidas las eslavas y el dual árabe |
| En Mix It quedaban en inglés los controles, el estado de sincronización, los rótulos de las pistas y las mezclas rápidas | Se incorporaron 12 recursos de controles en 53 carpetas y se cubrieron las demás variantes con herencia. Se reutilizaron y completaron 12 etiquetas compartidas. En español «No Bass» pasó a «Sin graves». Se conserva el nombre de cada preset, incluido Smooth Blend, tanto en el editor como en las transiciones guardadas. Se ajustan las etiquetas compactas y se pluralizan los pulsos |
| Persistían frases del idioma base o mal cortadas | Se corrigieron el reproductor en alemán, la actualización en francés, el historial en panyabí, la escucha compartida en japonés, indonesio y tailandés, las credenciales en tailandés, la guía en varios idiomas y el diagnóstico de conexión en árabe. Se completó iniciar radio en noruego nynorsk |

### Nombres y uso natural

Se respetan los nombres de productos y efectos. «Phaser Glide» y «Vinyl Backspin» se presentan con su nombre original. En español, «Crossfade» aparecía también como «Desvanecimiento» y «Transición suave». Se unificó el nombre entre español y español de Estados Unidos, con «Crossfade automático» y «Duración del crossfade». La explicación se expresa como «Mezcla el final de una canción con el inicio de la siguiente». Se mantienen Audio Lab, Audio Pass, Liquid Glass, ReplayGain, Reverb y los nombres de servicios. En Rewrap, los elementos más escuchados se distinguen de los marcados como favoritos.

Se comprobaron 418 coincidencias de terminología, incluidas siete comprobaciones por configuración y 13 adicionales en cada una de las dos variantes de español. [Detalle de términos](terminos.tsv). La prueba usa la etiqueta de la configuración con la herencia y la base cuando corresponde.

**Contabilidad.** El catálogo pasó de 62.501 a 81.019 entradas directas. Se añadieron 18.518, incluidas 32 claves base de widgets y Mix It, y se corrigieron 959 entradas existentes. Las cifras cuentan recursos, no líneas de XML. Un recurso plural puede corregir varias posiciones. No todos los textos añadidos son traducciones independientes. Se aprovecharon textos locales que ya existían, además de traducciones redactadas para este encargo. Se modificaron directamente 54 configuraciones. Bengalí de India hereda de bengalí e inglés de Canadá conserva las claves inglesas.

Se inventariaron 5.660 claves base, de las cuales 4.470 se encontraron por referencia estática. En ese conjunto, al comparar las mismas claves de la base inicial, se redujeron de 201.553 a 183.446 las combinaciones de idioma y clave sin entrada propia o heredada. Son 18.107 huecos cubiertos. Hay 409 claves con entrada local en todas las variantes. En español se pasó de 1.106 a 75 faltantes con uso detectado. Entre las restantes figuran OPUS, Tidal, Discord, 4K, HDMI, unidades, plantillas numéricas y títulos de ejemplo. No se considera erróneo todo término compartido.

La suma de **225.298 combinaciones sin entrada local** en el catálogo completo incluye recursos sin uso detectado. El cálculo interpreta `es-US`, `pt-BR`, `bn-IN` y `en-CA` con su idioma padre. Separamos chino simplificado y tradicional. Android puede elegir otros recursos según la lista de preferencias del sistema. También hay 1.410 coincidencias con el inglés entre los recursos con referencias en idiomas distintos del inglés. Se incluyen nombres propios y unidades. La comparación literal no permite determinar por sí sola la corrección lingüística.

El barrido de formatos identifica 55 diferencias de recuento en las categorías cero, uno o dos. Se listan en el anexo para inspección. Por ejemplo, el dual árabe puede expresar dos canciones sin insertar el número. No se detectaron valores vacíos pendientes con original no vacío ni desajustes fuera de estas categorías en la comparación de referencia. La prueba de argumentos protege índices y tipos y admite las variaciones gramaticales indicadas.

En español se añadieron 1.063 entradas directas y se corrigieron 81. El total incluye términos ya traducidos que se aprovecharon en una nueva ubicación. Los resultados por carpeta se detallan en [idiomas.tsv](idiomas.tsv).

Una búsqueda adicional destacó 384 coincidencias de varias palabras con el idioma base tras quitar nombres comunes y marcadores. Incluye nombres comerciales como Dolby Atmos y Material 3 Expressive. Se listan en `indicios-linguisticos.tsv` para revisión contextual. El conteo no equivale a errores confirmados.

### Medición de navegación

Se midieron Inicio, Buscar, Biblioteca y Vintage con las fuentes Inter Regular y SF Pro Display Regular incluidas en OPUS. Se cruzaron los 56 idiomas, anchos de 320, 360 y 412 dp y escalas de 1, 1,2 y 1,5. Se estimó el espacio de una pestaña restando 52 dp al ancho y dividiendo entre cuatro. Se consideraron saltos en espacios y guiones, y el ajuste al tamaño inferior. El método omite márgenes del sistema, fuentes ajenas, sustitución de caracteres, segmentación completa de Android y sus reglas de escala no lineal.

En la estimación inicial con Pillow y los textos finales, 1.224 de 4.032 combinaciones requieren glifos de otra fuente. Entre las 2.808 comparables, 599 pasaron de riesgo de recorte a caber en una o dos líneas. Quedaron 89 avisos de riesgo con esta heurística. Android puede dividir las palabras y usar fuentes de sustitución. Se contrastó después la estimación con el motor de Android, que se describe a continuación.

### Medidas en Android 11

La primera prueba en Android 13 se interrumpió sin producir resultados utilizables. En Android 11, una herramienta de diagnóstico escrita en Java se ejecutó mediante `app_process` en un emulador de solo lectura. Utilizó `TextPaint`, `StaticLayout`, los textos de ambos catálogos y las fuentes del repositorio. No se instaló OPUS. Se midió cada etiqueta con su configuración regional, dirección de escritura, separación de letras y fuentes de sustitución del sistema. Se usó una densidad de tres píxeles por dp para el cálculo y una escala lineal. Se reservaron 33 dp de alto para las dos líneas al aplicar el ajuste de tamaño.

| Etapa | Medidas que exceden el espacio | Total |
|---|---:|---:|
| Etiqueta original de una línea | 905 | 4.032 |
| Primera corrección con dos líneas y traducciones iniciales | 48 | 4.032 |
| Corrección de los nombres en los idiomas afectados | 0 | 4.032 |

En la primera corrección quedaron 47 casos ya problemáticos y uno nuevo. Se concentraron en las escalas 1,2 y 1,5, con 7 y 41 casos respectivamente. Se acortaron 18 nombres de Biblioteca y Vintage en 16 variantes. Se repitieron las 324 combinaciones modificadas y se conservaron las 3.708 medidas cuyos textos, fuentes y restricciones no habían cambiado. En español «Tu biblioteca» pasó a «Biblioteca». Con Inter a 320 dp y escala 1,5 pasó de tres líneas necesarias a dos. Este resultado por sí solo aún ocultaba un problema. En la muestra española «Biblioteca» dejaba la «a» en una segunda línea. Se activó la división automática según el idioma y el reparto equilibrado. Se midieron de nuevo los 638 casos de dos líneas. En el ensayo los que dejaban un solo carácter al final pasaron de 92 a 0 y todos conservaron dos líneas. En el caso español la separación quedó entre «Biblio» y «teca». El anexo `cortes.tsv` indica el punto de división con una barra vertical. La segmentación y los guiones pueden variar con el diccionario y la versión del dispositivo. A escala grande aún se ven cortes poco naturales, por ejemplo en francés «Reche» y «rcher». No se ha acreditado una separación silábica correcta en todos los idiomas.

Las siguientes imágenes muestran etiquetas aisladas dibujadas con el motor de Android. Se utilizaron Inter, 67 dp por etiqueta, 320 dp de ancho de referencia y el mismo acento de selección para las cuatro muestras, para comparar el cambio de color. Se omitieron iconos, animaciones y superficies de vidrio. Las columnas corresponden a Inicio, Buscar, Biblioteca y Vintage. En cada fondo se leen de arriba abajo el original y la corrección al 100 %, seguidos del original y la corrección al 150 %. La altura de las celdas de la imagen deja espacio adicional para comparar las formas de las letras.

| Español | Francés |
|---|---|
| ![Muestras de texto en español](muestras/es.png) | ![Muestras de texto en francés](muestras/fr.png) |

En esta prueba se dibujaron 896 etiquetas antes y otras 896 después. Android aplicó puntos suspensivos en 298 de las originales y en ninguna de las finales. Se contó cada combinación de tema, escala, idioma y pestaña. Se inspeccionó visualmente una selección de muestras. El ZIP contiene los 56 paneles, la [cuenta de elipsis](elipsis.tsv) y las matrices `medidas-android-inicial.tsv` y `medidas-android.tsv`. Cada archivo distingue la prueba de texto del recorrido visual de una pantalla completa.

### Formas plurales

Se consultaron las reglas ICU de Android 11 con 38 números enteros para cada una de las 56 configuraciones. Se cruzaron las categorías con los 89 recursos plurales del catálogo. De 189.392 selecciones, 52.630 usaron un recurso localizado o heredado y 136.762 usaron la base. En canciones, canciones de TV, canciones por importar y pulsos de Mix It, las 2.128 selecciones por recurso tuvieron entrada en el idioma correspondiente. Cuando falta una forma específica se usa la forma general `other`. El ejercicio comprueba la presencia de una forma para cada ejemplo, sin acreditar su naturalidad en contexto. El ZIP incluye `reglas-icu.tsv` y `seleccion-plurales.tsv`.

## Pruebas y seguimiento

Se ejecutaron las tareas `:app:compileArm64FossDebugKotlin` y `:app:testArm64FossDebugUnitTest` con Gradle sin conexión y JDK 21. Se compiló cada XML de valores también con AAPT2. No se ejecutaron tareas de empaquetado ni de publicación.

- El primer pase encontró dos fallos entre 611 pruebas. El fundido de texto invertía brevemente la dirección y la tinta terciaria de Vintage no alcanzaba el contraste mínimo en una tarjeta elevada. Ambos se corrigieron.
- En el segundo pase, una de las 612 pruebas falló por los saltos sobrantes al importar varias canciones. Tras la corrección, la prueba de recursos pasó.
- El pase final terminó correctamente con 612 pruebas en 109 clases. No hubo fallos ni omisiones. Se incluyeron las pruebas de color, ajustes, widgets, cambio de idioma, formato de cadenas, plurales y presencia de los controles de Mix It.
- Se evaluaron 6.980 formatos iniciales y 8.277 finales con `String.format`, tipos de ejemplo, índices y configuración regional. Ninguno de esos formatos lanzó excepciones. La comparación con la referencia se hizo aparte, ya que una cadena sin marcador puede imprimirse sin error aunque omita el dato.
- Se repitieron 27 de esas pruebas de forma independiente con JUnit sobre el árbol final. Pasaron las 27 de idioma, recursos, contraste y motor de Mix It. No se suman al recuento de pruebas únicas.
- La [tabla de recursos enlazados](enlace-recursos.tsv), leída con `aapt2 dump resources`, contiene las 19.477 entradas modificadas o añadidas, comprobadas por clave y configuración. De las 81.019 entradas directas, 80.907 aparecen en la tabla. Las 112 restantes corresponden a claves antiguas sin valor base.
- Android descartó [26 recursos sin valor predeterminado](sin-base.tsv). Ya estaban así en la base de la rama y no se encontraron referencias estáticas a esas claves. Se conservaron sus entradas locales. Persisten advertencias de compilación sobre API obsoletas y una consulta de Room con relaciones en `DatabaseDao.kt`. No se cambiaron el esquema ni las consultas de datos. En varias ejecuciones se registró además una excepción de KSP en el hilo de eventos de AWT al consultar un servicio de IntelliJ. Gradle continuó. En el último pase esa excepción no se reprodujo. No se observó una caída de OPUS en ejecución porque la aplicación no se abrió.

## Archivos y commits

Se modificaron 335 archivos de aplicación y pruebas, de los cuales 268 corresponden a recursos, 65 a código de producción y dos a pruebas. El anexo de archivos contiene las rutas y las líneas añadidas y eliminadas respecto a la base. La carpeta de auditoría se añadió después y no forma parte de estos 335 archivos.

- [1b54e6fd](https://github.com/josiwav/OPUS/commit/1b54e6fd0b0884814253b0712eb885fd0fa0abaf) Valores en blanco, argumentos de formato, perfiles, tutorial y pruebas de idioma.
- [5fa2a2e1](https://github.com/josiwav/OPUS/commit/5fa2a2e136a39fe6e2e7f7bdae49b7cb37c7b297) Contraste compartido, carátulas, reproducción, módulos, controles, Vintage y pruebas de color.
- [27fea241](https://github.com/josiwav/OPUS/commit/27fea241be59e12e20333da089f680a9e90f1b75) Acciones comunes, menús en español, Vintage, nombres y accesibilidad de widgets.
- [71919dbb](https://github.com/josiwav/OPUS/commit/71919dbbd148390d4d327c0fda48eda4ada86db5) Separación de mensajes concatenados y dos líneas para navegación.
- [d891badb](https://github.com/josiwav/OPUS/commit/d891badb80f3424d254c05d4c231f5b7ae0af6bd) Ajuste tipográfico y etiquetas de Vintage en español.
- [7a4e5429](https://github.com/josiwav/OPUS/commit/7a4e54298e87562759263774c65cc111f47be36b) Mensajes de cola, integración y retirada de descargas.
- [6cdc19a8](https://github.com/josiwav/OPUS/commit/6cdc19a85d1678b18b53e26b36a9e8690d5ed1b4) Acceso, sincronización, tutorial y restos de texto de la introducción.
- [b2f16a38](https://github.com/josiwav/OPUS/commit/b2f16a38dfadc1289b1931448e10c627ea76ca8c) Recuentos y formas gramaticales del botón de importar.
- [c4f172aa](https://github.com/josiwav/OPUS/commit/c4f172aa516d214ef6e4479ad28c1cbd5a997821) Recursos de Mix It y presentación localizada de las transiciones guardadas.
- [bbc42ad2](https://github.com/josiwav/OPUS/commit/bbc42ad25c664a0de77969ce0973e9e55e889b65) Nombres de efectos compartidos, guía, actualizaciones y confirmaciones de cuenta.
- [3b354535](https://github.com/josiwav/OPUS/commit/3b3545351ee0087e784bafb04cca1e8430d28c20) Nombres compactos de Biblioteca y Vintage tras la medición de Android.
- [aebc5ae4](https://github.com/josiwav/OPUS/commit/aebc5ae481b5addb3c7a707b505d6d49436fdce8) Reparto equilibrado y división de palabras según el idioma en navegación.
- [2c83b6a3](https://github.com/josiwav/OPUS/commit/2c83b6a3f9ba8546189a64c73ff00eec22386ca5) Nombres de funciones y efectos, controles y español contextual.

## Anexos y límites

El ZIP adjunto contiene este informe y una vista local en `index.html`. Los TSV usan UTF-8 y tabuladores. Conviene importarlos como texto para respetar formatos, signos y caracteres de todos los idiomas.

- `traducciones.tsv` detalla cada recurso añadido o corregido, ubicación, texto original, texto final y procedencia. En entradas nuevas el campo anterior se refiere a la ausencia de una entrada local. El campo base contiene el texto de referencia final.
- `catalogo.tsv`, `sin-entrada.tsv`, `plurales.tsv`, `idiomas.tsv` y `vintage.tsv` permiten consultar las entradas, las ausencias por idioma, las diferencias gramaticales y las correspondencias de Vintage.
- `cambios-kotlin.tsv` contiene los fragmentos comparados. `archivos.tsv`, `areas.tsv`, `inventario-*.tsv`, `composables-*.tsv` e `indicios-*.tsv` conservan el detalle del barrido. Las filas de indicios son candidatos para inspección y pueden incluir elementos decorativos, metadatos, animaciones o claves internas.
- `contraste.tsv` conserva los colores compuestos y sus razones. `medidas-navegacion.tsv` recoge las estimaciones por fuente y ancho. `pruebas-*.tsv` documenta las pruebas individuales. Los anexos `contraste-rgb.tsv`, `formatos-*.tsv`, `indicios-linguisticos.tsv` y `sin-base.tsv` contienen las comprobaciones adicionales. La carpeta `metodo` contiene las herramientas y datos de medición.

**Pendiente real.** La auditoría integral permanece abierta. Queda revisar el resto del catálogo y los literales de código en contexto, validar con hablantes nativos, comprobar texto ampliado y escritura de derecha a izquierda, y probar interfaces en dispositivos. No se acreditan contraste ni comportamiento de todos los estados de Liquid Glass, fondos del usuario, contenidos de terceros, perfiles, acceso, reproducción, video, widgets instalados, Android Auto o TV en ejecución. No se reutilizaron capturas anteriores como evidencia del candidato.
