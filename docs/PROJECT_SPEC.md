# Proyecto: Lector Universal Android — Especificación y Roadmap para OpenCode

## 0. Objetivo del proyecto

Construir una aplicación Android de lectura local-first para libros y documentos, inicialmente sin backend, sin cuentas y sin sincronización en la nube.

La aplicación debe permitir importar, organizar y leer contenido almacenado por el usuario en el dispositivo, conservando la posición de lectura incluso cuando la aplicación se cierre o el sistema destruya el proceso.

### Formatos objetivo

Primera etapa:

- PDF
- EPUB 2
- EPUB 3
- TXT

Segunda etapa:

- CBZ
- imágenes: JPG, JPEG, PNG, WEBP

Posibles etapas futuras:

- CBR
- audiolibros
- DAISY
- otros formatos de publicación

No intentar implementar todos los formatos en la primera versión.

---

# 1. Principios técnicos obligatorios

## 1.1 Local-first

La aplicación debe poder funcionar sin conexión a Internet para:

- importar libros
- consultar biblioteca
- abrir libros
- conservar progreso
- usar preferencias
- leer EPUB/PDF ya disponibles
- utilizar TTS cuando exista un motor/voz disponible en el dispositivo

No introducir backend en V1.

## 1.2 Separación estricta de responsabilidades

Seguir una arquitectura por capas y flujo unidireccional de datos.

Android recomienda separar al menos la capa de UI y la capa de datos, pudiendo añadirse una capa de dominio. También recomienda una única fuente de verdad, UDF, ViewModel, repositorios y corrutinas/Flow. [FUENTE: Android App Architecture]

https://developer.android.com/topic/architecture

La Activity no debe contener lógica de negocio ni almacenar el estado principal de la aplicación.

## 1.3 No depender directamente de rutas físicas cuando Android proporcione una URI

Para importar documentos externos utilizar Storage Access Framework (SAF):

- ACTION_OPEN_DOCUMENT para elegir un archivo.
- ACTION_OPEN_DOCUMENT_TREE si posteriormente se necesita que el usuario seleccione una carpeta.
- persistir permisos de URI cuando corresponda.

El SAF permite trabajar con documentos seleccionados por el usuario sin solicitar un permiso global de almacenamiento para ese caso. [FUENTE: Android Storage Access Framework]

https://developer.android.com/training/data-storage/shared/documents-files

No solicitar MANAGE_EXTERNAL_STORAGE. No es necesario para una aplicación lectora normal y Google Play restringe ese permiso a casos específicos.

## 1.4 No guardar los libros completos dentro de Room

Room almacenará metadatos, biblioteca, progreso, marcadores, anotaciones, etc.

El archivo original seguirá en el almacenamiento seleccionado por el usuario.

Solo copiar físicamente un archivo al almacenamiento privado de la aplicación si existe una razón concreta y documentada.

## 1.5 Reader Engine desacoplado

Nunca hacer que LibraryScreen conozca cómo renderizar un PDF o EPUB.

El sistema debe detectar el formato y delegar a un ReaderEngine específico.

Arquitectura conceptual:

```text
Archivo/URI
   ↓
PublicationDetector
   ↓
ReaderEngineFactory
   ↓
┌──────────────┬──────────────┬──────────────┬──────────────┐
│ EPUB         │ PDF          │ CBZ          │ TXT/Imagen   │
│ Readium      │ Readium/PDF  │ propio       │ propio       │
└──────────────┴──────────────┴──────────────┴──────────────┘
```

## 1.6 Usar Readium donde aporte valor

Readium Kotlin Toolkit ya proporciona infraestructura de bajo nivel para construir lectores Android/ChromeOS y soporta EPUB 2, EPUB 3 y PDF, además de navegación, paginación, scrolling, RTL, búsquedas y otras capacidades dependiendo del formato. Readium no construye la biblioteca ni la UI completa: esas partes son responsabilidad de nuestra aplicación. [FUENTE: Readium Kotlin Toolkit]

https://readium.org/kotlin-toolkit/latest/

Por tanto:

- Readium = motor/framework de publicación y navegación.
- Nuestra app = biblioteca, base de datos, UI, estado, preferencias, integración de archivos, anotaciones de aplicación, etc.

## 1.7 TTS significa Text-to-Speech

La sigla correcta es **TTS**, no TTL.

Android tiene una API nativa `android.speech.tts.TextToSpeech` para sintetizar voz a partir de texto y reproducirla o generar un archivo de audio. [FUENTE: Android TextToSpeech API]

https://developer.android.com/reference/android/speech/tts/TextToSpeech

Readium además incluye integración con el motor Android TTS para publicaciones textuales, por ejemplo EPUB. [FUENTE: Readium TTS]

https://github.com/readium/kotlin-toolkit/blob/develop/docs/guides/tts.md

Esto significa que no necesitamos construir un sintetizador de voz desde cero.

## 1.8 TTS por capas

Diseñar:

```text
TextToSpeechService (nuestra abstracción)
             ↓
AndroidTextToSpeechService
             ↓
android.speech.tts.TextToSpeech
```

Y para EPUB:

```text
EPUB
 ↓
Readium
 ↓
TTS Navigator
 ↓
Android TTS
```

Esto permite cambiar o ampliar el motor posteriormente sin rediseñar el lector.

---

# 2. Stack tecnológico

## 2.1 Base

- Kotlin
- Android Studio
- Gradle Kotlin DSL
- Jetpack Compose
- Material 3
- AndroidX
- Coroutines
- Flow
- ViewModel
- Navigation Compose
- Room
- DataStore
- Hilt

## 2.2 Persistencia

### Room

Usarlo para:

- libros
- autores/metadatos
- progreso
- favoritos
- colecciones
- marcadores
- highlights
- notas
- historial
- configuración que tenga estructura relacional si algún día fuese necesario

Room es la capa de persistencia de Jetpack sobre SQLite y proporciona comprobaciones de consultas durante compilación. [FUENTE: Android Room]

https://developer.android.com/training/data-storage/room

### DataStore

Usarlo para preferencias pequeñas:

- tema
- modo oscuro
- modo sepia
- tamaño de fuente
- margen
- velocidad TTS
- pitch TTS
- idioma preferido
- modo paginación/scroll
- RTL preferido
- preferencias del lector

DataStore está diseñado para datos pequeños y utiliza Flow/coroutines; para datos complejos o con relaciones debe utilizarse Room. [FUENTE: Android DataStore]

https://developer.android.com/topic/libraries/architecture/datastore

## 2.3 Trabajo de fondo

Usar coroutines para operaciones normales de lectura/procesamiento.

Usar WorkManager únicamente para trabajo diferible que deba continuar fuera de una pantalla, por ejemplo:

- importar una biblioteca grande
- generar previews/portadas en lote
- OCR de muchos documentos
- indexación en segundo plano

WorkManager es el programador recomendado por Android para trabajo diferible. [FUENTE: Android WorkManager]

https://developer.android.com/topic/libraries/architecture/workmanager

## 2.4 Inyección de dependencias

Usar Hilt para las dependencias de aplicación.

No usar Service Locator.

Evitar que ViewModel cree sus propios repositorios.

---

# 3. Arquitectura recomendada

```text
app/
├── core/
│   ├── common/
│   ├── model/
│   ├── storage/
│   ├── database/
│   ├── preferences/
│   └── dispatchers/
│
├── data/
│   ├── repository/
│   ├── datasource/
│   ├── database/
│   └── storage/
│
├── domain/
│   ├── model/
│   ├── repository/
│   └── usecase/
│
├── feature/
│   ├── library/
│   ├── reader/
│   ├── favorites/
│   ├── history/
│   ├── collections/
│   ├── bookmarks/
│   ├── annotations/
│   └── settings/
│
├── reader/
│   ├── api/
│   ├── core/
│   ├── epub/
│   ├── pdf/
│   ├── txt/
│   ├── image/
│   └── cbz/
│
└── service/
    ├── tts/
    ├── ocr/
    └── translation/
```

No crear esta cantidad de módulos Gradle desde el primer commit si todavía no hacen falta. Puede comenzar como un único módulo `app` con paquetes claros y dividirse en módulos Gradle cuando el código realmente lo justifique.

---

# 4. Modelo de dominio

## 4.1 Book

Representa un elemento de biblioteca.

Campos conceptuales mínimos:

```text
id
uri
uriPermissionState
fileName
format
title
author
publisher
language
coverUri
addedAt
lastOpenedAt
isFavorite
isFinished
```

No asumir que todos los formatos tienen autor, ISBN, portada o idioma.

## 4.2 ReadingProgress

Debe permitir guardar una posición precisa, no solo un porcentaje.

```text
bookId
progression
locatorJson/page/chapter/etc.
lastPage
lastChapter
updatedAt
```

La representación exacta de la posición debe depender del formato.

Ejemplos:

PDF:

```text
page = 142
zoom = 1.0
scrollX = 0
scrollY = ...
```

EPUB:

```text
href
progression
position
text context
```

CBZ:

```text
chapter/page index
```

Para EPUB, priorizar `Locator` de Readium como representación de posición cuando sea posible. Readium utiliza Locator para progresión, bookmarks, highlights y navegación de resultados. [FUENTE: Readium Getting Started]

https://github.com/readium/kotlin-toolkit/blob/develop/docs/guides/getting-started.md

## 4.3 Bookmark

```text
id
bookId
locator
label
createdAt
```

## 4.4 Highlight

```text
id
bookId
locator
selectedText
color
createdAt
```

## 4.5 Note

```text
id
bookId
locator
selectedText
content
createdAt
updatedAt
```

---

# 5. Reader API

Definir una abstracción antes de implementar cada formato.

Conceptualmente:

```kotlin
interface ReaderEngine {
    fun canOpen(publication: PublicationRef): Boolean
    suspend fun open(publication: PublicationRef): ReaderSession
}
```

No copiar exactamente esta interfaz como obligación; adaptar la implementación a Readium y a los requisitos reales.

El lector debe poder:

- abrir
- cerrar
- navegar anterior/siguiente
- ir a una posición
- obtener progreso
- restaurar posición
- buscar cuando el formato lo permita
- cambiar preferencias cuando el formato lo permita
- informar selección de texto cuando sea posible
- informar eventos de navegación

---

# 6. Navegación de la aplicación

Pantallas principales:

```text
Library
Reader
Favorites
History
Collections
Settings
```

La navegación puede ser:

```text
Library
 ├── Book Details
 │     └── Reader
 ├── Favorites
 │     └── Reader
 ├── History
 │     └── Reader
 └── Collections
       └── Reader
```

Usar una sola Activity como contenedor de la navegación Compose, siguiendo la arquitectura moderna recomendada por Android. [FUENTE: Android App Architecture]

---

# 7. Roadmap por versiones

Cada versión debe terminar con:

1. compilación correcta
2. pruebas existentes pasando
3. prueba manual de la funcionalidad
4. documentación actualizada
5. commit Git
6. tag Git
7. push a GitHub

Nunca implementar cinco versiones de una vez.

---

# V0.1 — Bootstrap del proyecto

## Objetivo

Crear una aplicación Android mínima que compile y tenga la arquitectura base.

## Implementar

- proyecto Kotlin
- Gradle Kotlin DSL
- Jetpack Compose
- Material 3
- una Activity
- navegación básica
- Hilt
- ViewModel
- repositorio de ejemplo
- Git inicial
- README
- `.gitignore`

## Pantallas

```text
LibraryScreen
SettingsScreen
```

## Reglas

Todavía no implementar lector.

Todavía no implementar Room.

Todavía no implementar Readium.

Primero asegurar que el esqueleto compila.

## Git

```bash
git add .
git commit -m "chore: initialize Android reader app"
git tag v0.1.0
git push origin main --tags
```

---

# V0.2 — Persistencia básica

## Objetivo

Introducir Room y DataStore.

## Room

Crear:

```text
BookEntity
ReadingProgressEntity
BookDao
ReadingProgressDao
AppDatabase
```

## DataStore

Crear:

```text
ReaderPreferences
ReaderPreferencesRepository
```

## Configuraciones iniciales

```text
theme
fontScale
readingMode
pageAnimation
```

## Pruebas

- insertar libro
- consultar libro
- actualizar favorito
- guardar progreso
- recuperar progreso
- persistir preferencias

## Git

```bash
git add .
git commit -m "feat: add local persistence"
git tag v0.2.0
git push origin main --tags
```

---

# V0.3 — Importación de archivos

## Objetivo

Permitir que el usuario seleccione un PDF o EPUB desde el selector de archivos de Android.

## Implementar

SAF:

```text
ACTION_OPEN_DOCUMENT
CATEGORY_OPENABLE
```

MIME types inicialmente:

```text
application/pdf
application/epub+zip
text/plain
```

Guardar en Room:

```text
uri
fileName
format
addedAt
```

Persistir permiso de URI cuando corresponda.

## Requisitos

Si el archivo ya existe en biblioteca, no duplicarlo.

La identidad inicial puede basarse en URI; posteriormente puede añadirse fingerprint/hash cuando sea necesario.

## UI

Botón:

```text
+ Añadir libro
```

Después:

```text
Biblioteca
 └── tarjeta del libro
```

## No implementar todavía

- lector
- portadas avanzadas
- OCR
- TTS

## Git

```bash
git add .
git commit -m "feat: import local publications"
git tag v0.3.0
git push origin main --tags
```

---

# V0.4 — Biblioteca real

## Objetivo

Convertir la pantalla inicial en una biblioteca funcional.

## Implementar

- lista
- grid
- orden por título
- orden por fecha añadido
- orden por último acceso
- búsqueda por título
- favoritos
- eliminar de biblioteca sin borrar físicamente el archivo
- historial reciente

## Modelo

Agregar:

```text
lastOpenedAt
isFavorite
isFinished
```

## Reglas

Eliminar de biblioteca NO debe significar automáticamente borrar el archivo del usuario.

Debe existir una acción separada para:

```text
Quitar de biblioteca
Eliminar archivo
```

La segunda solo se implementará cuando la manipulación de documentos esté correctamente diseñada con SAF.

## Git

```bash
git add .
git commit -m "feat: add functional library"
git tag v0.4.0
git push origin main --tags
```

---

# V0.5 — Readium + EPUB

## Objetivo

Abrir y leer EPUB 2/3 usando Readium Kotlin Toolkit.

Readium soporta EPUB 2 y EPUB 3 y proporciona navegación/paginación/scrolling/RTL para EPUB. [FUENTE: Readium]

## Implementar

- integración Readium
- abrir publicación desde URI
- obtener metadata
- navegación
- paginación
- scroll
- RTL
- preferencias básicas de lectura

## Preferencias

```text
tamaño de fuente
familia de fuente cuando aplique
margen
interlineado cuando aplique
modo página
modo scroll
color de fondo
modo oscuro
modo sepia
```

## Regla crítica

No modificar Readium innecesariamente.

Crear una capa de adaptación dentro de nuestra app:

```text
ReadiumAdapter
```

La UI nunca debe depender de detalles internos innecesarios de Readium.

## Git

```bash
git add .
git commit -m "feat: add EPUB reader with Readium"
git tag v0.5.0
git push origin main --tags
```

---

# V0.6 — Restauración del progreso

## Objetivo

Cerrar la aplicación, volver a abrir el libro y continuar exactamente desde la posición guardada.

## Implementar

Eventos del Reader:

```text
onPositionChanged
onPageChanged
onChapterChanged
onReaderClosed
```

Guardar progreso con debounce para no escribir en Room en cada pequeño evento de renderizado.

Ejemplo conceptual:

```text
navegación
 ↓
StateFlow
 ↓
debounce
 ↓
Repository
 ↓
Room
```

## Restaurar

Al abrir:

```text
Book
 ↓
ReadingProgressRepository
 ↓
último Locator
 ↓
Reader
 ↓
posición restaurada
```

## Git

```bash
git add .
git commit -m "feat: persist reading progress"
git tag v0.6.0
git push origin main --tags
```

---

# V0.7 — PDF

## Objetivo

Agregar lectura PDF.

Readium soporta PDF, pero su soporte de PDF utiliza un adaptador de motor PDF. Verificar la versión actual de Readium y el adaptador disponible antes de fijar dependencias. [FUENTE: Readium]

https://readium.org/kotlin-toolkit/latest/

## Implementar

- abrir PDF
- paginación
- scrolling cuando el motor lo permita
- zoom
- ajuste de página
- ajuste al ancho
- rotación
- navegación por página
- restauración de página

## Importante

No asumir que todas las funciones de EPUB existen igual en PDF.

PDF y EPUB son modelos de publicación diferentes.

Para PDF escaneado, la aplicación inicialmente solo mostrará las páginas como imágenes; la extracción de texto y OCR serán fases posteriores.

## Git

```bash
git add .
git commit -m "feat: add PDF reader"
git tag v0.7.0
git push origin main --tags
```

---

# V0.8 — TXT y lector de texto

## Objetivo

Agregar archivos de texto normales.

## Implementar

- TXT
- codificación UTF-8
- detección básica de contenido
- fuente
- tamaño
- margen
- interlineado
- paginación o scroll
- progreso

Crear `TextReaderEngine` separado.

## Git

```bash
git add .
git commit -m "feat: add text reader"
git tag v0.8.0
git push origin main --tags
```

---

# V0.9 — Marcadores

## Objetivo

Permitir guardar posiciones concretas del lector.

## Implementar

```text
Añadir marcador
Eliminar marcador
Listar marcadores
Abrir marcador
```

Room:

```text
BookmarkEntity
```

Para EPUB, almacenar Locator/representación serializable de posición.

Para PDF, almacenar número de página y estado necesario.

## Git

```bash
git add .
git commit -m "feat: add bookmarks"
git tag v0.9.0
git push origin main --tags
```

---

# V0.10 — Búsqueda en EPUB/TXT

## Objetivo

Buscar texto dentro de publicaciones textuales.

## Implementar

- campo de búsqueda
- siguiente coincidencia
- anterior coincidencia
- resultado con contexto
- abrir resultado
- historial opcional de búsqueda

Readium dispone de extracción/búsqueda de contenido textual y Locator para navegar a resultados. [FUENTE: Readium]

## Git

```bash
git add .
git commit -m "feat: add in-book search"
git tag v0.10.0
git push origin main --tags
```

---

# V0.11 — Highlights y notas

## Objetivo

Permitir seleccionar texto y anotarlo donde el formato lo permita.

## Implementar

- seleccionar texto
- resaltar
- cambiar color
- añadir nota
- listar anotaciones
- tocar una anotación y volver a ella

Room:

```text
HighlightEntity
NoteEntity
```

Readium dispone de Decoration API para highlighting en EPUB y otras capacidades según formato. [FUENTE: Readium]

## PDF

No asumir el mismo nivel de soporte de selección/anotación que EPUB. Implementar por capacidad real del motor PDF integrado.

## Git

```bash
git add .
git commit -m "feat: add highlights and notes"
git tag v0.11.0
git push origin main --tags
```

---

# V0.12 — TTS para lectura en voz alta

## Objetivo

Agregar lectura por voz.

## Qué significa TTS

TTS = Text-to-Speech = texto a voz.

Android proporciona `android.speech.tts.TextToSpeech`, una API nativa para sintetizar texto en voz y reproducirlo o generar audio. [FUENTE: Android]

https://developer.android.com/reference/android/speech/tts/TextToSpeech

## Diseñar servicio

```text
TtsService
├── isAvailable()
├── availableLanguages()
├── availableVoices()
├── speak()
├── pause()
├── resume()
├── stop()
├── setLanguage()
├── setSpeed()
└── setPitch()
```

La implementación Android debe encapsular `TextToSpeech`.

## Para EPUB

Preferir la integración de TTS de Readium cuando sea adecuada.

Readium tiene un TTS Navigator basado en el motor TTS de Android y permite configuración de idioma, velocidad y pitch. [FUENTE: Readium TTS]

https://github.com/readium/kotlin-toolkit/blob/develop/docs/guides/tts.md

## Funciones de UI

```text
▶ reproducir
⏸ pausar
⏹ detener
velocidad 0.5x–2.0x
pitch
idioma
voz
```

## Importante

TTS no convierte automáticamente un PDF escaneado o una imagen en voz.

Para eso primero hace falta OCR.

Flujo:

```text
PDF escaneado
 ↓
OCR
 ↓
texto
 ↓
TTS
```

## Android 11+

Cuando se usa el servicio TTS nativo, el manifest debe declarar la consulta al servicio TTS en `queries`. [FUENTE: Android TextToSpeech]

## Git

```bash
git add .
git commit -m "feat: add text to speech"
git tag v0.12.0
git push origin main --tags
```

---

# V0.13 — Manga / cómic / CBZ

## Objetivo

Agregar lectura de archivos CBZ e imágenes.

CBZ puede tratarse inicialmente como un ZIP que contiene páginas de imágenes ordenadas.

## Crear

```text
ComicReaderEngine
ImageReaderEngine
```

## Funciones

- ordenar páginas correctamente
- página siguiente/anterior
- zoom
- ajuste a pantalla
- RTL
- lectura vertical
- lectura horizontal
- transición fluida
- recordar página

## Importante

Readium marca actualmente CBZ como parcialmente implementado, por lo que no depender del soporte CBZ de Readium para esta fase. Mantener un motor propio para CBZ. [FUENTE: Readium]

## Git

```bash
git add .
git commit -m "feat: add CBZ and comic reader"
git tag v0.13.0
git push origin main --tags
```

---

# V0.14 — OCR

## Objetivo

Reconocer texto dentro de:

- PDF escaneado
- imágenes
- manga
- páginas sin capa textual

## Arquitectura

No acoplar OCR al ReaderScreen.

```text
OcrService
├── LocalOcrService
└── Future providers...
```

## Flujo

```text
Image/PDF page
 ↓
OCR
 ↓
recognized text
 ↓
TextResult
```

Guardar resultados solo cuando sea útil; no duplicar imágenes innecesariamente.

## Funciones

- reconocer página actual
- mostrar texto reconocido
- copiar
- buscar
- traducir
- enviar a TTS

## Git

```bash
git add .
git commit -m "feat: add OCR service"
git tag v0.14.0
git push origin main --tags
```

---

# V0.15 — Traducción

## Objetivo

Traducir texto seleccionado o texto obtenido mediante OCR.

## Arquitectura

```text
TranslationService
```

No acoplar la aplicación a un único proveedor.

Interfaz conceptual:

```kotlin
interface TranslationService {
    suspend fun translate(
        text: String,
        sourceLanguage: String?,
        targetLanguage: String
    ): TranslationResult
}
```

Primera implementación puede ser local u online según el motor elegido posteriormente.

## Funciones

- traducir selección
- traducir OCR
- copiar traducción
- intercambiar idioma
- detectar idioma cuando el proveedor lo permita

## Política

La traducción online debe ser opcional y claramente indicada al usuario.

No enviar documentos completos a servicios externos sin consentimiento explícito.

## Git

```bash
git add .
git commit -m "feat: add translation service"
git tag v0.15.0
git push origin main --tags
```

---

# V0.16 — Colecciones

## Objetivo

Organización de biblioteca.

## Implementar

```text
Colección
 ├── nombre
 ├── descripción opcional
 └── libros
```

Ejemplos:

```text
Trabajo
Estudio
Novelas
Manga
Pendientes
Terminados
```

Room:

```text
CollectionEntity
CollectionBookCrossRef
```

## Git

```bash
git add .
git commit -m "feat: add collections"
git tag v0.16.0
git push origin main --tags
```

---

# V0.17 — UX avanzada del lector

## Objetivo

Mejorar la experiencia de lectura.

## Implementar

- pasar página con gesto
- animación de página configurable
- tap zones
- gesto de doble toque
- pinch-to-zoom
- brillo de pantalla opcional
- ocultar barras automáticamente
- navegación rápida por página
- slider de progreso
- miniatura/preview cuando sea apropiado
- orientación configurable
- pantalla completa

## Regla

No sacrificar rendimiento por animaciones.

La lectura debe priorizar:

1. respuesta táctil
2. estabilidad
3. legibilidad
4. bajo consumo

## Git

```bash
git add .
git commit -m "feat: improve reading experience"
git tag v0.17.0
git push origin main --tags
```

---

# V0.18 — Accesibilidad

## Objetivo

Hacer que la app sea utilizable con características de accesibilidad Android.

## Revisar

- TalkBack
- content descriptions
- contraste
- tamaños de texto
- navegación por teclado
- focus order
- touch targets
- escalado de fuentes
- soporte RTL

## Git

```bash
git add .
git commit -m "feat: improve accessibility"
git tag v0.18.0
git push origin main --tags
```

---

# V0.19 — Rendimiento y estabilidad

## Objetivo

Preparar la app para uso real.

## Probar

- EPUB pequeños
- EPUB grandes
- PDF pequeño
- PDF de cientos/miles de páginas
- PDF escaneados
- CBZ con cientos de imágenes
- archivos grandes
- almacenamiento lento
- SD removida
- archivo movido/eliminado
- URI sin permiso
- aplicación finalizada por Android
- rotación
- cambio de idioma
- modo oscuro

## Revisar

- memoria
- fugas de memoria
- ANR
- recomposiciones innecesarias
- escrituras excesivas en Room
- consumo de batería

## Git

```bash
git add .
git commit -m "perf: optimize reader stability and performance"
git tag v0.19.0
git push origin main --tags
```

---

# V0.20 — Preparación para publicación

## Objetivo

Dejar una versión publicable.

## Checklist

- applicationId final
- nombre final
- icono
- splash screen
- versionCode
- versionName
- firma release
- ProGuard/R8 si corresponde
- permisos mínimos
- política de privacidad si aplica
- Data Safety de Google Play
- contenido y clasificación
- screenshots
- descripción
- pruebas en varios dispositivos
- build release

## Google Play

La cuenta de desarrollador de Google Play tiene actualmente una tarifa única de registro de USD 25. Las cuentas personales nuevas están sujetas además a requisitos de prueba antes del acceso a producción, actualmente incluyendo una prueba cerrada con al menos 12 testers durante 14 días consecutivos. Verificar las políticas actuales de Google Play justo antes de publicar porque pueden cambiar.

## Git

```bash
git add .
git commit -m "release: prepare v1.0.0"
git tag v1.0.0
git push origin main --tags
```

---

# 8. Roadmap posterior a V1

No implementar estas cosas antes de tener una V1 estable.

## V1.1 — Importación masiva

- seleccionar carpeta con SAF
- descubrir PDF/EPUB/TXT/CBZ
- importar en background
- progreso
- detección de duplicados
- recuperación ante errores

## V1.2 — Escaneo inteligente

- detectar cambios en carpetas seleccionadas
- actualizar biblioteca
- detectar archivos eliminados

No usar MANAGE_EXTERNAL_STORAGE simplemente para escanear todo el dispositivo.

## V1.3 — Audiolibros

Añadir:

- MP3
- M4B
- AAC
- navegación por capítulos
- progreso de audio
- velocidad
- dormir/timer

## V1.4 — Sincronización

Solo después de que la aplicación local sea sólida.

Posible arquitectura futura:

```text
Android
   ↓
Sync Repository
   ↓
API
   ↓
Backend
   ↓
Database
```

## V2 — iOS

Reutilizar la arquitectura conceptual, no asumir que el código Android se reutilizará directamente.

---

# 9. Estructura final de datos

Conceptualmente:

```text
Book
 ├── ReadingProgress
 ├── Bookmark *
 ├── Highlight *
 ├── Note *
 └── Collection *
```

Y:

```text
Book
 ├── metadata
 ├── source URI
 ├── format
 └── ReaderCapabilities
```

---

# 10. ReaderCapabilities

Cada formato debe informar qué puede hacer.

Ejemplo conceptual:

```text
ReaderCapabilities
 ├── canSearch
 ├── canSelectText
 ├── canHighlight
 ├── canTTS
 ├── canZoom
 ├── canScroll
 ├── canPaginate
 ├── supportsRTL
 └── supportsAnnotations
```

Esto evita que la UI muestre botones que el formato no soporta.

Ejemplo:

```text
EPUB
✓ buscar
✓ seleccionar
✓ resaltar
✓ TTS
✓ paginar
✓ RTL

PDF escaneado
✗ buscar inicialmente
✗ seleccionar inicialmente
✓ zoom
✓ paginar

PDF + OCR
✓ OCR
✓ buscar después del OCR
```

---

# 11. Reglas para OpenCode

Estas reglas deben mantenerse durante todo el proyecto.

## Regla 1

No implementar funcionalidades futuras anticipadamente.

Si estamos en V0.6, no empezar OCR porque "será útil después".

## Regla 2

Cada versión debe dejar el proyecto compilable.

## Regla 3

No romper una versión anterior para introducir una nueva funcionalidad sin una razón técnica documentada.

## Regla 4

Antes de añadir una librería externa:

1. comprobar que sigue mantenida
2. revisar licencia
3. revisar compatibilidad con la versión actual de Android/Gradle/Kotlin
4. revisar problemas conocidos
5. evitar dependencias duplicadas

## Regla 5

Para versiones de librerías no copiar números antiguos de ejemplos de Internet.

Consultar la documentación oficial actual antes de fijar versiones.

Especialmente:

- Kotlin
- Android Gradle Plugin
- Compose
- Room
- Hilt
- Navigation
- Readium

## Regla 6

No actualizar todas las dependencias en cada feature.

Una versión funcional debe permanecer estable.

## Regla 7

No introducir arquitectura excesiva.

El código debe ser modular, pero no crear 30 módulos Gradle sin necesidad.

## Regla 8

Toda funcionalidad importante debe tener como mínimo:

- prueba unitaria cuando sea aplicable
- prueba de repositorio cuando sea aplicable
- prueba de UI cuando sea aplicable
- prueba manual documentada

## Regla 9

No borrar los archivos originales del usuario durante una importación.

## Regla 10

No almacenar el contenido completo de libros en Room.

## Regla 11

No colocar Context en ViewModels o dominio si puede evitarse.

## Regla 12

No realizar I/O pesado en Main thread.

## Regla 13

Usar `suspend`, coroutines y Flow apropiadamente.

## Regla 14

Las escrituras de progreso deben tener debounce/throttling.

## Regla 15

El Reader no debe conocer Room directamente.

Debe pasar por un repositorio o contrato de dominio.

---

# 12. Estrategia Git

Usar `main` siempre estable.

Para trabajo de una nueva versión:

```bash
git checkout -b feature/v0.5-epub-reader
```

Durante el desarrollo:

```bash
git add .
git commit -m "feat: ..."
```

Cuando la versión esté terminada:

```bash
git checkout main
git merge --no-ff feature/v0.5-epub-reader
git tag v0.5.0
git push origin main --tags
```

Si trabajas solo y quieres simplificar aún más, también es válido trabajar directamente sobre `main` y crear un commit/tag al finalizar cada versión. Lo importante es no dejar una versión rota como la referencia principal.

---

# 13. Estrategia de commits

Preferir:

```text
feat: nueva funcionalidad
fix: corrección
refactor: cambio interno sin cambiar funcionalidad
perf: mejora de rendimiento
test: pruebas
docs: documentación
chore: mantenimiento
build: cambios de compilación/dependencias
```

Ejemplos:

```text
feat: add EPUB import
feat: persist reading progress
feat: add PDF reader
feat: add TTS controls
fix: restore EPUB locator correctly
perf: debounce progress writes
refactor: isolate reader engines
```

---

# 14. Estrategia de pruebas por versión

## Unit tests

Probar especialmente:

- detectores de formato
- repositorios
- casos de uso
- serialización de Locator
- progreso
- favoritos
- colecciones
- parser de nombres/metadatos

## Instrumented tests

Probar:

- Room en dispositivo/emulador
- SAF
- navegación
- Activity lifecycle
- Reader
- TTS

## UI tests

Probar flujos críticos:

```text
Añadir libro
→ aparece en biblioteca
→ abrir
→ avanzar
→ cerrar
→ abrir nuevamente
→ posición restaurada
```

---

# 15. Manejo de errores

Toda apertura de publicación debe poder fallar de forma controlada.

Casos:

```text
archivo inexistente
URI sin permiso
archivo corrupto
formato no soportado
EPUB inválido
PDF inválido
libro protegido
memoria insuficiente
archivo eliminado
almacenamiento no disponible
```

Nunca permitir crash simplemente porque el usuario seleccionó un archivo inválido.

Mostrar mensajes comprensibles.

---

# 16. Seguridad y privacidad

La aplicación debe seguir el principio de mínimos permisos.

Preferir:

```text
SAF
```

antes que permisos amplios de almacenamiento.

No recopilar:

- historial de lectura
- títulos
- contenido de libros
- anotaciones
- archivos

salvo que en una futura función de nube exista un consentimiento explícito.

La app debe poder funcionar sin cuenta.

---

# 17. Rendimiento del lector

## EPUB

No cargar todo el libro en memoria como String gigante.

## PDF

No renderizar simultáneamente cientos de páginas a máxima resolución.

Implementar cache/lazy loading según las capacidades del motor PDF.

## CBZ

No descomprimir todas las páginas permanentemente a memoria.

Cargar página bajo demanda.

## Imágenes

Usar decodificación y tamaño adecuados.

No crear Bitmaps gigantes innecesarios.

---

# 18. Portadas

La portada debe ser una representación de biblioteca, no una obligación para abrir el documento.

Orden de prioridad:

```text
metadata/cover oficial
 ↓
primera página apropiada
 ↓
placeholder
```

Cachear thumbnails en lugar de generar imágenes enormes cada vez.

---

# 19. Estado de lectura

Estados mínimos:

```text
NOT_STARTED
IN_PROGRESS
FINISHED
```

La determinación de FINISHED debe considerar la posición real del formato y no solamente una cifra redondeada.

---

# 20. Continuar leyendo

La biblioteca debe tener una sección:

```text
Continuar leyendo
```

Ordenada por `lastOpenedAt`.

Cada tarjeta debe mostrar:

```text
título
portada
progreso
último capítulo/página si aplica
```

---

# 21. Qué debe hacer OpenCode en cada versión

Cada prompt de implementación debería seguir esta estructura:

```text
VERSION
OBJETIVO
RESTRICCIONES
ARQUITECTURA AFECTADA
ARCHIVOS QUE CREAR/MODIFICAR
IMPLEMENTACIÓN
PRUEBAS
CRITERIOS DE ACEPTACIÓN
GIT
```

Ejemplo:

```text
Implementa V0.6.

No implementes ninguna funcionalidad de V0.7 o posteriores.

Antes de tocar código:
1. revisa la arquitectura existente
2. revisa Room y Reader
3. identifica dónde se produce el evento de navegación

Implementa:
- ReadingProgressRepository
- persistencia del Locator
- restauración al abrir
- debounce de escrituras

Pruebas:
- abrir EPUB
- avanzar
- cerrar
- abrir nuevamente
- verificar posición

Criterios de aceptación:
- compila
- tests pasan
- no se crean archivos temporales innecesarios
- no se modifica la API de otros ReaderEngine

Al finalizar:
- muestra archivos modificados
- ejecuta tests
- ejecuta build
- propone commit
```

---

# 22. Orden recomendado definitivo

```text
V0.1   Proyecto
V0.2   Room + DataStore
V0.3   Importación SAF
V0.4   Biblioteca
V0.5   EPUB + Readium
V0.6   Progreso persistente
V0.7   PDF
V0.8   TXT
V0.9   Marcadores
V0.10  Búsqueda
V0.11  Highlights + notas
V0.12  TTS
V0.13  CBZ + imágenes
V0.14  OCR
V0.15  Traducción
V0.16  Colecciones
V0.17  UX avanzada
V0.18  Accesibilidad
V0.19  Rendimiento/estabilidad
V0.20  Publicación

V1.0   Primera versión pública estable
```

---

# 23. Dependencias conceptuales finales

```text
                      ┌────────────────────┐
                      │   Jetpack Compose  │
                      └─────────┬──────────┘
                                │
                         UI / Navigation
                                │
                      ┌─────────▼──────────┐
                      │      ViewModel     │
                      └─────────┬──────────┘
                                │
                           Use Cases
                                │
                      ┌─────────▼──────────┐
                      │    Repositories    │
                      └───────┬───────┬────┘
                              │       │
                 ┌────────────┘       └─────────────┐
                 ▼                                  ▼
              Room/DataStore                 Reader Engines
                                                   │
                                  ┌────────────────┼───────────────┐
                                  ▼                ▼               ▼
                               Readium            PDF            CBZ
                                EPUB
                                  │
                    ┌─────────────┴────────────┐
                    ▼                          ▼
                  Search                      TTS
                                             │
                                             ▼
                                  Android TextToSpeech
```

---

# 24. Resultado esperado de V1.0

Al alcanzar V1.0, el usuario debe poder:

1. Abrir la aplicación.
2. Importar PDF, EPUB, TXT y CBZ.
3. Verlos en una biblioteca.
4. Buscar libros.
5. Marcar favoritos.
6. Crear colecciones.
7. Abrir un libro.
8. Leer EPUB con paginación/scroll.
9. Leer PDF con zoom/navegación.
10. Leer TXT.
11. Leer CBZ/manga.
12. Continuar exactamente desde donde dejó cada publicación, dentro de lo que permita el formato.
13. Crear marcadores.
14. Resaltar y añadir notas donde el formato/engine lo permita.
15. Buscar texto cuando exista texto indexable.
16. Utilizar TTS para contenido textual compatible.
17. Utilizar OCR posteriormente para documentos escaneados.
18. Traducir posteriormente texto seleccionado/OCR.
19. Utilizar la aplicación sin una cuenta y sin backend.
20. Mantener la biblioteca y el progreso localmente.

---

# 25. Reglas de compatibilidad y documentación actual

Antes de implementar cada versión, OpenCode debe comprobar la documentación oficial actual de:

- Android Developers
- Kotlin
- Jetpack Compose
- AndroidX
- Readium Kotlin Toolkit
- Google Play Console

No asumir que los números de versión de este documento siguen siendo los mismos meses después.

Especialmente Readium: su documentación actual muestra soporte completo para EPUB 2/3 y PDF, mientras que CBZ aparece como parcialmente implementado; por eso la estrategia del proyecto debe mantenerse separada por ReaderEngine. [FUENTE: Readium]

https://readium.org/kotlin-toolkit/latest/

---

# 26. Fuentes principales

- Android App Architecture: https://developer.android.com/topic/architecture
- Android Room: https://developer.android.com/training/data-storage/room
- Android DataStore: https://developer.android.com/topic/libraries/architecture/datastore
- Storage Access Framework: https://developer.android.com/training/data-storage/shared/documents-files
- Android TextToSpeech: https://developer.android.com/reference/android/speech/tts/TextToSpeech
- Readium Kotlin Toolkit: https://readium.org/kotlin-toolkit/latest/
- Readium Kotlin Toolkit GitHub: https://github.com/readium/kotlin-toolkit
- Readium TTS guide: https://github.com/readium/kotlin-toolkit/blob/develop/docs/guides/tts.md

---

# FIN

La regla más importante del proyecto es: **una versión funcional a la vez**.

No saltar de V0.1 directamente a OCR, traducción, TTS, nube y sincronización. Construir el núcleo primero, versionarlo con Git, verificarlo, subirlo a GitHub y recién después continuar con la siguiente versión.
