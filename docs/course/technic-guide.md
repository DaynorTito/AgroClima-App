# Guia tecnica para el proyecto final

## Proposito y alcance

Este documento releva los ejemplos disponibles en `dia1`, `dia2`, `dia3` e `InstaClonDia4` a `InstaClonDia12`. Resume que se practica, como esta implementado y que patrones conviene llevar a un proyecto individual. Esta basado en el codigo encontrado, no solo en los titulos del temario.

Los proyectos `InstaClonDia4` a `InstaClonDia12` son iteraciones diarias de una misma aplicacion de ejemplo. No son nueve modulos de una unica app: cada carpeta es un proyecto Android separado y conserva buena parte del codigo de dias anteriores.

## Recorrido del curso

El README del repositorio indica que cada semana comprende dos clases y permite reconstruir este orden. Las semanas 7 y 8 se reservan para presentacion, pero no hay carpetas de codigo propias para esas semanas.

| Semana y ejemplos | Contenido que se observa en el codigo | Referencias |
| --- | --- | --- |
| 1: `dia1`, `dia2` | Estructura de una app Android, Activity, layout XML, eventos e Intent entre pantallas; fundamentos de Kotlin, nullabilidad, funciones, lambdas, colecciones y clases. | [dia1 MainActivity](dia1/app/src/main/java/com/example/dia1/MainActivity.kt), [dia2 Ejemplos](dia2/app/src/main/java/com/example/dia2_1/Ejemplos.kt), [dia2 clases](dia2/app/src/main/java/com/example/dia2_1/EjemplosClases.kt) |
| 2: `dia3`, `InstaClonDia4` | Herencia, interfaces/clases de dominio, primer uso de Compose dentro de una Activity con `ComposeView`, modelos `User` y `Story`, datos de prueba y pantallas XML. | [dia3 MainActivity](dia3/app/src/main/java/com/example/dia3/MainActivity.kt), [dia4 modelos](InstaClonDia4/app/src/main/java/com/example/instaclondia4/data), [dia4 UI](InstaClonDia4/app/src/main/java/com/example/instaclondia4/ui) |
| 3: `InstaClonDia5`, `InstaClonDia6` | Construccion de la interfaz del clon: XML, ViewBinding, listas con RecyclerView/adapters, Compose con `LazyRow`/`LazyColumn`, carga de imagenes con Glide/Coil y recursos visuales. | [dia5 UI](InstaClonDia5/app/src/main/java/com/example/instaclondia4/ui), [dia6 Compose](InstaClonDia6/app/src/main/java/com/example/instaclondia4/ui/compose), [dia6 adapters](InstaClonDia6/app/src/main/java/com/example/instaclondia4/ui/xml/recycler) |
| 4: `InstaClonDia7`, `InstaClonDia8` | Ciclo de vida, estado de pantalla, Fragments, ViewModel, LiveData, Repository de prueba, Navigation Component, grafo de navegacion y barra inferior. | [dia7 perfil y ViewModels](InstaClonDia7/app/src/main/java/com/example/instaclondia4/ui/profile), [dia8 Activity](InstaClonDia8/app/src/main/java/com/example/instaclondia4/ui/MainActivity.kt), [grafo de navegacion](InstaClonDia8/app/src/main/res/navigation/main_nav_graph.xml), [dia8 repository](InstaClonDia8/app/src/main/java/com/example/instaclondia4/data/repostory) |
| 5: `InstaClonDia9`, `InstaClonDia10` | Preferencias con DataStore y modo oscuro; persistencia relacional con Room, Entity, DAO, base de datos y repositorio local. | [dia9 preferencias](InstaClonDia9/app/src/main/java/com/example/instaclondia4/data/preferences), [dia10 Room](InstaClonDia10/app/src/main/java/com/example/instaclondia4/data/db), [dia10 repository](InstaClonDia10/app/src/main/java/com/example/instaclondia4/data/repostory) |
| 6: `InstaClonDia11`, `InstaClonDia12` | Retrofit/OkHttp y serializacion para API; integracion de red con Room, comentarios relacionados, conversiones entre modelos, subida de imagen y sincronizacion con WorkManager. | [dia11 servicio Retrofit](InstaClonDia11/app/src/main/java/com/example/instaclondia4/data/service/retrofit), [dia12 implementacion de repositorio](InstaClonDia12/app/src/main/java/com/example/instaclondia4/data/repostory/PostRepositoryImpl.kt), [dia12 Worker](InstaClonDia12/app/src/main/java/com/example/instaclondia4/domain/SyncPostsWorker.kt), [dia12 Room](InstaClonDia12/app/src/main/java/com/example/instaclondia4/data/db) |
| 7 y 8: presentacion final | El README las describe como etapas de presentacion, sin proyectos Android separados en este repositorio. | [README del curso](README.md) |

### Diferencia entre temario y codigo

El README titula la semana 5 como redes/corrutinas y la semana 6 como persistencia. Sin embargo, al seguir las carpetas en el orden que el mismo README establece, `InstaClonDia9` agrega DataStore, `InstaClonDia10` agrega Room y Retrofit aparece en `InstaClonDia11`; WorkManager e integracion ampliada aparecen en `InstaClonDia12`. Para saber que se implemento, esta guia prioriza esa evidencia del codigo. Si el trainer uso otra distribucion en clase, confirmar el orden con las notas del curso.

## Patrones tecnicos para aplicar

### 1. Kotlin y estructura Android

- Usa Kotlin con `val` por defecto y `var` solo cuando el estado deba cambiar. Modela entidades sencillas con `data class`.
- Expresa valores opcionales con tipos anulables (`String?`) y resuelvelos de forma explicita; evita confiar en `!!` para ocultar estados no contemplados.
- Mantiene la Activity como punto de entrada y coordinacion de la pantalla. En XML, infla el layout y conecta controles/eventos; pasa datos entre pantallas con Intent y extras cuando corresponda.
- Maneja el ciclo de vida Android y guarda estado efimero que deba sobrevivir a una recreacion. No uses una variable de Activity como almacenamiento permanente.
- Usa `enableEdgeToEdge` e insets si el contenido dibuja detras de las barras del sistema, como se ve desde `dia1`.

### 2. UI: elegir XML, Compose o una mezcla deliberada

Los ejemplos muestran ambas alternativas:

- XML: layouts en `res/layout`, ViewBinding habilitado en Gradle, listas `RecyclerView` y adapters/ViewHolders. Este patron aparece en [dia6](InstaClonDia6/app/src/main/java/com/example/instaclondia4/ui/xml).
- Compose: `Activity.setContent`, funciones `@Composable`, `Scaffold`, `Modifier`, `LazyRow` y `LazyColumn`. Ejemplo: [HomeComposeActivity](InstaClonDia6/app/src/main/java/com/example/instaclondia4/ui/compose/HomeComposeActivity.kt).
- El curso usa las dos tecnologias en paralelo para ensenarlas. Para una app nueva, el agente debe usar la tecnologia elegida de forma consistente y no duplicar una pantalla completa en XML y Compose, salvo que haya una razon concreta de interoperabilidad.
- Para listas largas, usa una lista perezosa (`RecyclerView` o `LazyColumn`) y un modelo de datos por elemento. Evita construir manualmente todas las filas dentro de un layout estatico.
- Las imagenes remotas se cargan con Glide en XML y Coil en Compose en los ejemplos. Elegir una libreria acorde a la UI y configurar placeholders, errores y descripciones accesibles.
- Mantener textos en `strings.xml`, dimensiones compartidas en `dimens.xml`, colores en recursos y descripciones accesibles para iconos/imagenes informativas.

### 3. Fragments, estado y navegacion

- Para la app basada en el recorrido del curso, usa una Activity contenedora y Fragments para destinos principales; el ejemplo conecta un `NavHostFragment` a `BottomNavigationView` con `setupWithNavController`.
- Declara destinos y acciones en `res/navigation/main_nav_graph.xml`. Usa argumentos explicitos (preferentemente Safe Args si se incorpora) para pasar identificadores o datos pequenos entre destinos.
- Mantiene estado y logica de pantalla en un ViewModel, no en la vista. La vista observa `LiveData` o `Flow` y renderiza los estados; al destruirse la vista, evita conservar referencias a Views.
- En Fragments, colecta Flows con el ciclo de vida de la vista, como `viewLifecycleOwner` y `repeatOnLifecycle(STARTED)`, patron visible en [HomeFragment](InstaClonDia8/app/src/main/java/com/example/instaclondia4/ui/home/HomeFragment.kt).
- Conserva la navegacion y el estado de la UI separados de las llamadas a red y base de datos.

### 4. Capas de datos y Repository

El ejemplo va evolucionando de listas mockeadas a una capa `data` con Repository, base local y servicio remoto. Para el proyecto final conserva esa separacion aunque el dominio sea distinto:

- `ui`: Activities/Fragments/Compose y ViewModels. Transforma acciones del usuario en operaciones y expone estado de pantalla.
- `domain`: modelos/reglas de negocio cuando aporten claridad. No copies esta capa solo por el nombre; debe evitar que UI o API dependan de detalles innecesarios.
- `data`: interfaces/implementaciones Repository, fuentes local/remota, DTOs, Entities y conversiones entre representaciones.
- `utils`: utilidades pequenas, sin convertirlo en un lugar para logica central.
- Define un contrato de Repository y oculta detras de el si los datos vienen de mocks, Room o una API. El ejemplo de Repository aparece en [dia8](InstaClonDia8/app/src/main/java/com/example/instaclondia4/data/repostory/PostRepository.kt) y las fuentes de datos se amplian en dias posteriores.
- Inyecta dependencias de forma clara. Los ejemplos exponen un contenedor desde `Application`; en el proyecto, centraliza la creacion de dependencias y evita instanciar clientes o bases de datos dentro de cada pantalla.

### 5. Corrutinas y red

- Declara operaciones de red como `suspend` y ejecutalas desde `viewModelScope` u otro scope ligado al ciclo de vida, nunca bloqueando el hilo principal.
- Define endpoints en una interfaz Retrofit; configura Retrofit, serializador y OkHttp en un cliente unico. Revisa [InstaApi](InstaClonDia11/app/src/main/java/com/example/instaclondia4/data/service/retrofit/InstaApi.kt) y [SupabaseClient](InstaClonDia11/app/src/main/java/com/example/instaclondia4/data/service/retrofit/SupabaseClient.kt).
- Modela respuestas remotas como DTOs y conviertelas a modelos de dominio o Entities. No hagas que la UI dependa directamente de la forma JSON del servidor.
- Representa estados de carga, contenido, vacio y error. Maneja fallos HTTP, problemas de conectividad y reintentos sin tragarte errores silenciosamente.
- Incluye permiso `INTERNET` en el Manifest cuando uses red. No guardes tokens, claves privadas ni credenciales reales en el codigo o en Git; usa configuracion local/segura y restringe las claves publicables en el servidor.
- Decide como conviven API y cache local. Una estrategia razonable es leer la UI desde Room y sincronizar cambios remotos a Room, en vez de alternar arbitrariamente entre dos fuentes.

### 6. Persistencia: DataStore y Room

- Usa DataStore para preferencias pequenas y tipadas (por ejemplo, nombre o preferencia de tema). Expone cambios como `Flow` y modifica valores con operaciones `suspend`. Ejemplo: [PreferencesDataStore](InstaClonDia9/app/src/main/java/com/example/instaclondia4/data/preferences/PreferencesDataStore.kt).
- Usa Room para datos estructurados y consultables. Crea `@Entity`, `@Dao` y una clase `RoomDatabase`; ofrece observaciones con `Flow` y cambios con operaciones suspendidas. Ejemplos: [PostEntity](InstaClonDia10/app/src/main/java/com/example/instaclondia4/data/db/entities/PostEntity.kt), [PostDao](InstaClonDia10/app/src/main/java/com/example/instaclondia4/data/db/dao/PostDao.kt) y [InstaDb](InstaClonDia10/app/src/main/java/com/example/instaclondia4/data/db/InstaDb.kt).
- Define claves, indices, relaciones, reglas de borrado y migraciones segun el modelo real. No incrementes la version de Room sin una migracion apropiada ni uses destructive migration para datos de usuario.
- Mantiene conversiones entre DTO, Entity y modelo de UI/dominio en funciones dedicadas. Si se modelan relaciones (por ejemplo, publicaciones y comentarios), usa relaciones Room y prueba su consulta.
- Para una accion que deba sobrevivir al cierre de la pantalla y funcionar cuando haya conectividad, usa WorkManager con restricciones de red y politica de reintentos. Para trabajo corto ligado a una pantalla, usa `viewModelScope` en cambio.

### 7. Tema oscuro y sistema visual

El ejemplo final establece una paleta semantica en [colores claros](InstaClonDia12/app/src/main/res/values/colors.xml) y sobreescribe los mismos nombres en [values-night](InstaClonDia12/app/src/main/res/values-night/colors.xml). El tema base usa `Theme.Material3.DayNight.NoActionBar` en [themes.xml](InstaClonDia12/app/src/main/res/values/themes.xml). Android selecciona automaticamente los recursos de `values-night` cuando el modo del sistema es oscuro.

Replica la idea, no necesariamente los colores de Instagram:

- Define nombres semanticos como `background`, `surface`, `primaryText`, `secondaryText`, `divider`, `primaryAction` y `error`; no asignes colores literales diferentes en cada pantalla.
- Crea recursos alternativos con los mismos nombres bajo `res/values-night/colors.xml`. Usa contrastes legibles para texto, controles, estados deshabilitados y separadores.
- Configura un tema DayNight que consuma esos recursos. Si el usuario puede forzar claro/oscuro desde ajustes, persiste esa opcion en DataStore y aplica el modo global de AppCompat; si no existe esa necesidad, respeta el modo del sistema.
- No cambies cada componente por separado ni uses negro puro para todas las superficies sin una decision de diseno. Valida ambas paletas en todas las pantallas.
- Agrupa espaciados, tamanos de iconos y texto en dimensiones/estilos compartidos. El ejemplo final incluye [dimens.xml](InstaClonDia12/app/src/main/res/values/dimens.xml).

### 8. Gradle y calidad

- Centraliza versiones y aliases de librerias en `gradle/libs.versions.toml`; agrega solo dependencias que el proyecto usa. Habilita ViewBinding, Compose, KSP o serialization unicamente si son necesarios.
- Declara permisos y componentes en el Manifest con el nivel de exportacion apropiado. Para camara/archivos, revisa permisos y APIs modernos; no solicites permisos que la app no usa.
- Reemplaza las pruebas de plantilla por pruebas de comportamiento: conversiones/modelos, ViewModels, DAO/Repository y al menos recorridos clave de UI. Verifica estados de carga/error y recreacion de pantalla.
- Antes de dar por terminado el proyecto, compila, ejecuta las pruebas disponibles y prueba claro/oscuro, navegacion, rotacion/recreacion, modo sin red y persistencia tras reiniciar.

## Lo que no conviene copiar literalmente

Estos proyectos son material didactico incremental. Algunas partes muestran conceptos, no una implementacion lista para produccion:

- No clones las carpetas diarias como arquitectura del proyecto final ni mantengas codigo duplicado de versiones anteriores.
- Revisa las operaciones asincronas y sus errores. Por ejemplo, el `SyncPostsWorker` de dia 12 inicializa `allSynced` en `false` y nunca lo vuelve `true`; tal como esta escrito, siempre informa fallo. Un agente debe corregir y probar esa logica, no copiarla sin revision.
- Evita llamadas que ignoran resultados, excepciones vacias, credenciales en codigo, dependencias duplicadas o recursos hardcodeados. Los ejemplos contienen partes incompletas propias de una clase.
- No uses una API real si el proyecto solo necesita una demo offline; puede implementarse primero el contrato Repository con datos locales y dejar la integracion remota como una etapa definida.
- El uso simultaneo de XML y Compose en el clon sirve para comparar tecnicas, no implica que cada proyecto deba tener dos implementaciones de cada pantalla.

## Lista de requisitos para el proyecto individual

Antes de programar, el agente debe aclarar o proponer con el usuario: problema que resuelve, usuarios, funciones imprescindibles, pantallas, origen de datos (local, API o mixto), datos que deben persistir, permisos requeridos y alcance realista. Luego debe:

1. Construir una app Android en Kotlin con pantallas navegables y una UI consistente; usar Fragments y Navigation Component si sigue el patron XML del curso, o explicar la alternativa si elige Compose de punta a punta.
2. Separar UI, ViewModels y acceso a datos; usar modelos tipados y Repository en lugar de mezclar SQL/API en Activities o Fragments.
3. Implementar una lista o conjunto de elementos con una UI eficiente, carga de imagen cuando aplique, estados vacio/cargando/error y acciones del usuario observables.
4. Persistir preferencias con DataStore y datos estructurados con Room cuando los requisitos lo justifiquen.
5. Si hay servidor, consumirlo con Retrofit y corrutinas, convertir DTOs, manejar errores y definir como se actualiza la cache local. Usar WorkManager solo para sincronizacion diferida confiable.
6. Entregar paleta clara y oscura con recursos semanticos (`values`/`values-night`), layouts adaptables, strings y dimensiones en recursos y accesibilidad basica.
7. Configurar dependencias y permisos minimos, evitar secretos en el repositorio, y agregar pruebas enfocadas en las reglas y recorridos principales.
8. Validar build, pruebas, navegacion, tema claro/oscuro, persistencia, rotacion/recreacion y comportamiento offline antes de cerrar.

## Instruccion base para entregar a otro agente

> Construye mi proyecto Android individual en Kotlin aplicando los patrones tecnicos que aparecen en `GUIA_PROYECTO_FINAL.md` y en los ejemplos del curso. Primero resume los requisitos y propone pantallas, datos, arquitectura y alcance; luego implementa incrementalmente y valida cada etapa. Sigue el estilo demostrado en los ejemplos cuando sea adecuado: UI separada de ViewModels y Repository, Fragments/Navigation si se elige XML, listas eficientes, Room para datos estructurados, DataStore para preferencias, Retrofit con corrutinas para una API y WorkManager solo para sincronizacion diferida. Implementa tema claro/oscuro con colores semanticos en `values` y `values-night`. No copies errores, codigo incompleto, secretos, dependencias innecesarias ni las dos versiones de una misma UI por defecto. Explica las decisiones que no puedan deducirse de mis requisitos y termina con compilacion, pruebas y una lista de lo implementado y pendiente.

Completa esa instruccion con el nombre/objetivo del proyecto, funciones requeridas, publico, datos a guardar, API disponible, restricciones de tiempo y capturas/referencias visuales si existen.