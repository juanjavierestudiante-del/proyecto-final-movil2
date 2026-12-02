# AGENTS.md — Atajo

## 1. Descripción del proyecto

Atajo es una aplicación Android nativa desarrollada en Java, enfocada inicialmente en las zonas céntricas de La Paz, Bolivia.

Tiene dos funcionalidades principales:

- **Llegar rápido:** calcular rutas combinando teleférico, minibuses, micros y caminata.
- **Turismo:** explorar lugares turísticos mediante mapas, fotografías y descripciones.

El objetivo inicial es desarrollar una demo funcional y visualmente atractiva.

## 2. Prioridades

Orden de importancia:

1. Diseño visual y experiencia de usuario (UI/UX).
2. Funcionalidades reales y funcionales.
3. Integración con mapas y ubicaciones.
4. Cálculo de rutas.
5. Organización y calidad del código.
6. Seguridad avanzada y escalabilidad, para etapas posteriores.

No sacrificar la presentación visual ni las funcionalidades por implementar infraestructura innecesaria.

## 3. Tecnologías

- Java nativo para Android.
- XML Views para interfaces.
- Android Studio.
- OpenStreetMap con osmdroid (`org.osmdroid:osmdroid-android`).
- Google Places SDK solo si una funcionalidad concreta lo justifica.
- JSON para almacenamiento local.
- Dijkstra para el cálculo de rutas.

No utilizar Kotlin, Flutter ni React Native.

## 4. Arquitectura

Mantener una arquitectura sencilla, modular y fácil de comprender.

Paquetes principales:

- `ui/`: pantallas y navegación.
- `maps/`: integración y administración de mapas.
- `routing/`: algoritmos y cálculo de rutas.
- `models/`: modelos de datos.
- `data/`: repositorios y almacenamiento local.

Evitar abstracciones y capas innecesarias.

No implementar inicialmente backend, PostgreSQL, Redis, Kubernetes ni microservicios.

## 5. Funcionalidades

### Llegar rápido

Permitir seleccionar origen y destino mediante búsqueda o selección en el mapa.

Transportes:

- Teleférico.
- Minibuses.
- Micros.
- Caminata.

Generar tres alternativas:

- Más rápida.
- Más económica.
- Menos transbordos.

Mostrar tiempo, distancia, costo aproximado, transbordos y pasos del recorrido.

Utilizar un grafo multimodal y Dijkstra con diferentes criterios de optimización.

Los recorridos iniciales se almacenarán localmente en JSON.

### Turismo

- Lugares turísticos registrados localmente.
- Categorías.
- Fotografías.
- Descripciones.
- Marcadores en el mapa.
- Información de ubicación.
- Acceso a cómo llegar.

Las recomendaciones de usuarios se implementarán posteriormente.

## 6. Mapas y tráfico

OpenStreetMap será el proveedor principal, mediante osmdroid. No exige clave de API ni cuenta de facturación.

Utilizar:

- osmdroid con teselas de OpenStreetMap.
- Google Places SDK solo si una funcionalidad concreta lo justifica.

OpenStreetMap no ofrece capa de tráfico, por eso la demo no muestra tráfico en tiempo real. Las duraciones son estimaciones propias del motor de rutas.

Diferenciar siempre datos reales y estimaciones.

No inventar recorridos, horarios ni información de transporte.

## 7. Diseño visual

El diseño visual es una prioridad fundamental.

Buscar una experiencia moderna, atractiva y profesional.

Características:

- Interfaz limpia.
- Buena jerarquía visual.
- Tarjetas modernas.
- Iconografía consistente.
- Animaciones sutiles.
- Transiciones fluidas.
- Navegación intuitiva.
- Mapas integrados visualmente con la interfaz.

Evitar diseños genéricos, interfaces administrativas y componentes decorativos sin funcionalidad.

## 8. Reglas de desarrollo

- Inspeccionar antes de modificar.
- Mantener el código simple y legible.
- Evitar dependencias innecesarias.
- No crear funcionalidades ficticias.
- Todos los botones deben realizar acciones.
- Probar las funcionalidades implementadas.
- Compilar después de cambios importantes.
- Corregir errores antes de continuar.
- No sobrescribir configuraciones existentes sin revisar.

La seguridad avanzada y la escalabilidad empresarial quedan en segundo plano durante la demo. Mantener únicamente las protecciones básicas necesarias para el funcionamiento.

## 9. Metodología de trabajo

Desarrollar incrementalmente:

1. Configuración inicial del proyecto.
2. Diseño de pantalla principal.
3. Navegación.
4. Integración del mapa (OpenStreetMap).
5. Módulo Turismo.
6. Motor de rutas.
7. Tráfico y estimaciones.
8. Pruebas y preparación de la demo.

No implementar todo simultáneamente.

Cada etapa debe quedar funcional antes de avanzar.

## 10. Instrucción principal

Priorizar siempre una demo visualmente atractiva y funcional.

Evitar sobreingeniería, documentación innecesaria e infraestructura que no aporte valor a la primera entrega.

Tomar decisiones técnicas simples que permitan avanzar rápidamente sin dificultar futuras ampliaciones.

## 11. Comandos verificados

- Compilar debug: `./gradlew :app:assembleDebug`
- Instalar en dispositivo/emulador: `./gradlew :app:installDebug`
- Lint: `./gradlew :app:lintDebug`
- APK: `app/build/outputs/apk/debug/app-debug.apk`

Entorno: Java 21, AGP 9.2.1, Gradle 9.4.1, compileSdk 36, minSdk 26, package `com.atajo.app`. El proyecto usa Java y XML Views; no añadir Kotlin ni Compose. Los lugares viven en `app/src/main/assets/places.json` y sus ilustraciones se resuelven por nombre desde `res/drawable`.

## 12. Mapas (OpenStreetMap)

- SDK: `org.osmdroid:osmdroid-android`, versión en `gradle/libs.versions.toml`.
- No hay clave de API ni facturación: las teselas de OpenStreetMap son gratuitas y se cachean en `cache/osmdroid/tiles`.
- `com.atajo.app.maps.MapEngine` centraliza la configuración: teselas `MAPNIK`, User-Agent propio exigido por la política de OSM, atribución con `CopyrightOverlay` y gestos dentro del `NestedScrollView`.
- `com.atajo.app.AtajoApp` ejecuta `MapEngine.configure` antes de que cualquier pantalla infle su `MapView`.
- Las pantallas usan `MapView` directamente (`@id/map_view`), con controles propios de zoom y sin capa de tráfico (OSM no la ofrece).
- Las coordenadas de los lugares están en `places.json`; no duplicarlas en Java.

## 13. Motor de rutas multimodal

- Algoritmo Dijkstra con cola de prioridad y estado expandido `(nodeId, lastTransport, lastRouteId)` para calcular transbordos de forma exacta.
- Criterios de optimización: `FASTEST` (tiempo), `CHEAPEST` (costo), `FEWEST_TRANSFERS` (transbordos).
- Red demostrativa local en `app/src/main/assets/transit_graph.json` con nodos representativos del centro y laderas de La Paz (Plaza Murillo, San Francisco, El Prado, Sopocachi, Terminal, Cementerio, Teleférico Línea Roja, etc.) y aristas multimodales (caminata, teleférico, minibús, micro).
- El planeador `RoutePlanner` conecta automáticamente ubicaciones arbitrarias mediante caminatas iniciales y finales a las paradas y estaciones accesibles.
## 14. Plazas y origen UMSA (Fase 05)

- Las plazas de "Llegar rápido" viven en `app/src/main/assets/plazas.json`, separadas de `places.json` para no alterar las categorías ni los filtros de Turismo.
- El origen por defecto es `umsa-informatica` (Carrera de Informática UMSA, Monoblock Central) y siempre es editable; no confundirlo con el campus de Cota Cota.
- Las plazas y su acceso rápido aparecen solo en `RouteFragment`; sus marcadores permanecen visibles en el mapa de esa pantalla.
- `PlazaParser` y `PlazaRepository` cargan el catálogo; reutilizan el modelo `Place`.
- Las caminatas de `transit_graph.json` incluyen `path` con geometría peatonal real obtenida con Valhalla FOSSGIS (perfil pedestrian). Los traslados de transporte son datos demostrativos y su trazado es aproximado, no oficial.
- `RoutePlanner` entra a la red por el nodo exacto cuando el punto está a menos de 8 m; la caminata directa solo se usa como respaldo estimado (máximo 1500 m) cuando no existe ruta en la red.

## 15. Tarifas y ubicación GPS (Fase 06)

- Las tarifas viven en `com.atajo.app.routing.fare` (`FarePolicy`, `GeneralFarePolicy`, `StudentFarePolicy`, `FareQuote`). `transit_graph.json` ya no contiene precios.
- La modalidad se elige con `FareType` (GENERAL/STUDENT) y se inyecta en `RoutePlanner`/`MultimodalRouter`; no se acopla a cuentas de usuario.
- El cobro es por abordaje: varios tramos de la misma línea sin caminata cuentan una vez; la caminata rompe el abordaje; el teleférico diferencia primera línea y transbordo directo.
- `FareQuote` separa `amount` (visible) de `rankingAmount` (comparación). Una tarifa sin límite superior justificable queda `comparable = false` y sin importe inventado; CHEAPEST prioriza rutas comparables y no compara importes nulos.
- `LocationValidator`, `LocationFix`, `GpsLocationProvider` y `CoveragePolicy` implementan «Mi ubicación» con `LocationManager` nativo, sin Google Play Services. El origen GPS solo se conecta a un nodo a ≤ 250 m; el enlace cuenta distancia/tiempo una vez y se marca estimado. La lectura `last-known` requiere confirmación del usuario.

## 16. Cuenta, login y perfil (Fase 07.1)

- El login es opcional: `MainActivity` sigue siendo el launcher y los tres módulos se usan sin cuenta. El acceso a la cuenta está en el avatar superior derecho de Inicio.
- `ui/auth/LoginFragment` y `ui/auth/RegisterFragment` viven en `nav_graph.xml`; el bottom nav se oculta en esas pantallas. `ui/profile/ProfileFragment` muestra y edita el perfil.
- Usuarios y perfiles: `SharedPreferences("atajo_users")` con JSON (`UserJsonCodec`). Sesión: `SharedPreferences("atajo_session")` con el id activo. No se usa Room ni DataStore.
- Contraseñas: PBKDF2WithHmacSHA256 con salt aleatorio (`PasswordHasher`); nunca texto plano. Es una medida básica de demo, no seguridad de producción.
- Foto de perfil: Android Photo Picker (`PickVisualMedia`), copia recortada a `filesDir/profile_photos/<userId>.jpg` y solo se guarda el nombre del archivo. Sin permisos de almacenamiento.
- La lógica de usuarios (`UserCatalog`, `UserInitials`, `UserJsonCodec`, `PasswordHasher`) es pura Java y se prueba en JVM.

## 17. Galería turística y Cloudinary (Fase 07.2)

- Cada ficha turística tiene galería propia: fotos oficiales + aportaciones de comunidad. La galería completa vive en `PlaceGalleryFragment` y la vista ampliada en `PhotoViewerDialog`.
- `official_photos.json` contiene el catálogo oficial (URL, publicId, autor, licencia y fuente). Si falta o está vacío, la interfaz usa un placeholder neutro; no se usan ilustraciones locales.
- La prioridad de portada es oficial → comunidad → placeholder. El hero de Inicio usa una fotografía oficial con crédito; la ficha y la galería solo muestran fotografías reales. No se empaquetan ilustraciones `scene_*` ni `ill_hero_city`.
- Las aportaciones se guardan en `SharedPreferences("atajo_tourism_photos")` y se asocian a `placeId` + `userId`. El APK sube con el preset unsigned `atajo_unsigned`; nunca incluye API Key ni API Secret.
- `CloudinaryConfig`, `CloudinaryUploader`, `ImagePreparer`, `MultipartBodyBuilder` y `RemoteImageLoader` implementan subida/caché sin SDK externo. El script local `/tmp/opencode/cloudinary_setup.py` crea el preset y sube las fotos oficiales; el secreto se pasa por variable de entorno o `getpass`, nunca se guarda en el proyecto.
- Limitación: los metadatos son locales, por lo que las aportaciones no se sincronizan entre dispositivos. Las imágenes sí quedan en Cloudinary.

## 18. Atajo Intelligence y modelo de tiempos (Fase 07.3)

- `com.atajo.app.ml` contiene un modelo de regresión lineal Ridge con 11 features; `com.atajo.app.routing.time.SegmentTimeEstimator` es la única interfaz que conoce el router.
- El dataset `app/src/main/assets/ml/travel_time_demo.csv` es **simulado**: 800 filas, semilla `20261129`. No representa tiempos reales del transporte paceño. El generador vive en `app/src/test/java/com/atajo/app/ml/SyntheticDatasetGenerator.java` y el CSV se verifica byte a byte en pruebas.
- `AtajoIntelligence` entrena al iniciar, separa 80/20 por `(modo, boarding)`, evalúa solo con test y activa el modelo únicamente si supera las guardas (R² test ≥ 0.75, mejora de MAE frente a media y heurística, pesos no negativos).
- El estado de `MultimodalRouter` es `(nodo, último transporte, última línea, último vehículo, última ruta del vehículo, transbordos reales)`. `C_max = 1 + N(1 + 2V + 2R_typed)` acota los contextos y se calcula sobre el grafo real, incluidos los nodos virtuales de `RoutePlanner`.
- FASTEST usa duración estimada; FEWEST_TRANSFERS usa transbordos reales; CHEAPEST usa dos fases (comparables primero; si no hay, duración y transbordos).
- La caminata es proporcional a la distancia, sin intercepto ni mínimo por arista. El clamp es `[0, 180]` min.
- La hora pico se simula con el reloj; la lluvia no se estima ni se consulta. La documentación completa está en `docs/ATAJO_INTELLIGENCE.md`.
