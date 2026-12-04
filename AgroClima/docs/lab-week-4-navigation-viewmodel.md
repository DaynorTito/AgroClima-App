# Laboratorio Semana 4: Actividades 2 y 3

## Alcance revisado

Se revisó el proyecto Android AgroClima antes de realizar cambios. La aplicación ya contenía modelos, datos mock, `RecyclerView`, layouts de lista y detalle, y una actividad inicial creada con Jetpack Compose. El flujo real disponible representa plantas, no una lista independiente de cultivos. Por esta razón, el identificador único `Plant.id` se usa para recuperar el detalle exacto y `Plant.cropId` se transmite como información asociada. Usar solo `cropId` para abrir el detalle sería ambiguo porque varios registros pueden compartir el mismo identificador de cultivo.

## Actividad 2: navegación entre Fragments

### Arquitectura aplicada

La aplicación conserva la pantalla Compose inicial. Desde `MainActivity`, el usuario abre `MainListActivity`. Esta Activity utiliza `FragmentContainerView` y `NavHostFragment`, por lo que la navegación restante se ejecuta entre `MainListFragment` y `DetailsFragment` dentro del mismo host.

```mermaid
flowchart TD
    A[MainActivity - Compose] -->|Open plant list| B[MainListActivity]
    B --> C[MainListFragment]
    C -->|SafeArgs: plantId + cropId| D[DetailsFragment]
    D -->|Botón de navegación atrás / gesto atrás| C
```

### Grafo de navegación

El archivo [nav_graph.xml](../app/src/main/res/navigation/nav_graph.xml) establece `plantListFragment` como destino inicial. Desde él existe la acción `action_plantList_to_details`, cuyo destino es `detailsFragment`. El destino de detalle recibe:

- `plantId`: identificador único y obligatorio usado para encontrar la planta.
- `cropId`: identificador nullable asociado al cultivo mostrado en el detalle.

Esta separación evita confundir una colección de plantas con una planta individual. La implementación sigue el modelo y los datos existentes sin añadir pantallas duplicadas.

### SafeArgs

SafeArgs está configurado en el plugin de la aplicación y en el plugin raíz:

- [app/build.gradle.kts](../app/build.gradle.kts): aplica `androidx.navigation.safeargs.kotlin`.
- [build.gradle.kts](../build.gradle.kts): declara la versión 2.10.2 del plugin SafeArgs.
- [libs.versions.toml](../gradle/libs.versions.toml): centraliza las dependencias de Navigation.

Al seleccionar una fila, `PlantAdapter` entrega el objeto `Plant` a `MainListFragment`. El Fragment usa la clase generada por SafeArgs para navegar:

```kotlin
MainListFragmentDirections.actionPlantListToDetails(
    plantId = plant.id,
    cropId = plant.cropId
)
```

La clase generada garantiza tipos compatibles con los argumentos definidos en el XML. `DetailsFragment` recibe `plantId` mediante el delegado `navArgs`; después llama `PlantDetailViewModel.loadPlant(plantId)`, que recupera la planta única desde `PlantRepository`. También evita cargas duplicadas cuando el identificador y el estado no han cambiado.

### Navegación hacia atrás

El detalle se abre como un destino adicional sobre la lista mediante `navigate()`. Android conserva automáticamente la instancia anterior en el stack de navegación. Por ello, el botón de atrás del sistema o la barra de navegación del sistema devuelve a `MainListFragment` sin crear una Activity nueva ni eliminar el estado de la lista.

### Cómo verificar esta actividad

1. Ejecutar la aplicación en un emulador o dispositivo físico.
2. Presionar **Open plant list** en la pantalla Compose.
3. Seleccionar una planta del `RecyclerView`.
4. Confirmar que se muestra el detalle correspondiente.
5. Pulsar atrás y comprobar que se vuelve a la misma lista.
6. Rotar el dispositivo en el detalle y confirmar que el estado sigue visible.

La ejecución física fue realizada en un dispositivo Android conectado mediante `adb`. Se verificaron navegación inicial, apertura de una fila, detalle y regreso. Las capturas obtenidas están guardadas en `docs/screenshots`.

## Actividad 3: ViewModel y gestión de estado

### Estado de la lista

`PlantListViewModel` mantiene la carga de plantas mediante `MutableStateFlow<PlantListUiState>`. La interfaz expone una referencia immutable `StateFlow<PlantListUiState>`:

- `Loading`: se muestra el indicador de carga.
- `Success`: contiene la lista obtenida del repositorio.
- `Error`: contiene el mensaje mostrado al usuario.

El ViewModel conserva el estado ante cambios de configuración porque pertenece al ciclo de vida del Fragment. No contiene Views, Activities ni referencias a Fragments. La operación se inicia en `viewModelScope`, por lo que se cancela si el ViewModel deja de existir.

La implementación está en [PlantListViewModel.kt](../app/src/main/java/com/example/agroclima/ui/viewmodel/PlantListViewModel.kt).

### Estado del detalle

`PlantDetailViewModel` recibe el `plantId` desde el Fragment después de que SafeArgs lo extrae con `navArgs`. Consulta `PlantRepository` y expone estados `Loading`, `Success` o `Error`. El identificador cargado se conserva dentro del ViewModel para evitar solicitar nuevamente el mismo registro durante recreaciones de la vista.

La implementación está en [PlantDetailViewModel.kt](../app/src/main/java/com/example/agroclima/ui/viewmodel/PlantDetailViewModel.kt).

Se considera una respuesta exitosa únicamente cuando el repositorio devuelve una planta distinta de `null`. Si falta el identificador o no existe coincidencia, el Fragment muestra un estado de error controlado en vez de cerrarse o lanzar una excepción.

### Observación de estado desde los Fragments

Los dos Fragments realizan la recolección dentro de:

- `viewLifecycleOwner.lifecycleScope`
- `repeatOnLifecycle(Lifecycle.State.STARTED)`

Esta combinación actualiza la UI solo mientras la vista está iniciada y cancela la recolección al detenerse o destruirse la vista. Evita trabajar con una vista recreada o muerta.

`MainListFragment` renderiza carga, éxito y error. `DetailsFragment` oculta o muestra el contenedor principal y enlaza los datos recibidos.

### Gestión de rotación

La recreación de la vista vuelve a observar el mismo StateFlow del ViewModel existente. El ViewModel conserva el último `plantId` y el estado `Loading`, `Success` o `Error`, evitando una carga duplicada. SafeArgs entrega nuevamente el identificador mediante `navArgs` al recrearse el Fragment.

Como el repositorio es mock y no existen datos editables locales, no se necesita persistencia adicional para este laboratorio. Para sobrevivir a muerte del proceso se requeriría un repositorio persistente o SavedStateHandle con datos adecuados.

### Cómo verificar esta actividad

1. Abrir la lista y observar el indicador mientras se inicia el ViewModel.
2. Confirmar que aparecen todas las plantas sin referencias manuales en el Fragment.
3. Abrir el detalle y comprobar los estados de carga, éxito o error.
4. Rotar el dispositivo desde la lista y desde el detalle.
5. Comprobar que no se duplican observadores ni se pierde el dato mostrado.
6. Detener el emulador y revisar Logcat para confirmar que no aparecen referencias de Fragments dentro de los ViewModels.

## Datos y repositorio

La arquitectura preserva el mock existente mediante `PlantRepository`:

- `getPlants()`: devuelve `PlantMockData.allPlants`.
- `getPlantById(plantId)`: busca el elemento único por `Plant.id`.

Este repositorio está en [PlantRepository.kt](../app/src/main/java/com/example/agroclima/data/repository/PlantRepository.kt). No se incorporó una API ni un backend, siguiendo el alcance solicitado.

## Pruebas y resultados

La revisión final se ejecutó con:

```bash
cd '/home/university/Documents/JU/7th SEM/android/grupo8/AgroClima'
./gradlew testDebugUnitTest assembleDebug
```

Resultados obtenidos:

- `BUILD SUCCESSFUL`.
- 23 pruebas unitarias ejecutadas.
- 0 fallos.
- 0 pruebas omitidas.
- APK generado: [app-debug.apk](../app/build/outputs/apk/debug/app-debug.apk).
- Informe HTML: [index.html](../app/build/reports/tests/testDebugUnitTest/index.html).

Las pruebas existentes verifican también el resultado mock para `plant-0001` y el caso desconocido `plant-9999` en [PlantRepositoryTest.kt](../app/src/test/java/com/example/agroclima/PlantRepositoryTest.kt).

No se ejecutaron pruebas instrumentadas de UI porque no hay emulador o dispositivo conectado a `adb` en esta sesión. El APK sí fue creado y la navegación fue verificada mediante compilación y análisis de su grafo.

## Evidencias para el informe o presentación

Las siguientes capturas son necesarias para justificar visualmente las actividades. No se deben reemplazar por imágenes inventadas.

### Evidencia de Actividad 2

1. **Pantalla inicial de Compose:** mostrar el botón **Open plant list**.
2. **Pantalla de lista:** mostrar varias filas de plantas en el `RecyclerView`.
3. **Selección y navegación:** mostrar una fila seleccionada y la transición hacia el detalle.
4. **Pantalla de detalle:** mostrar datos distintos al identificador seleccionado; idealmente el nombre y `Plant ID` de la planta abierta.
5. **Regreso:** mostrar que el botón o gesto atrás devuelve a la lista sin reiniciar la aplicación.
6. **Grafo XML:** capturar `nav_graph.xml` mostrando el destino inicial, la acción y los argumentos `plantId` y `cropId`.
7. **Código SafeArgs:** capturar `MainListFragment.kt` con la llamada a `MainListFragmentDirections` y `DetailsFragment.kt` con `navArgs` y `loadPlant`.

### Evidencia de Actividad 3

1. **Estado de carga:** mostrar el `ProgressBar` durante la apertura inicial de la lista o del detalle.
2. **Estado exitoso:** mostrar la lista o el detalle cargado desde el repositorio mock.
3. **Estado de error:** provocar o preparar una navegación con argumento ausente o desconocido y mostrar el mensaje controlado.
4. **Rotación:** tomar una captura antes y después de rotar el emulador; el dato debe permanecer visible.
5. **Código StateFlow:** capturar `PlantListViewModel.kt` y `PlantDetailViewModel.kt` mostrando `_uiState`, `StateFlow`, `loadedPlantId` y `loadPlant`.
6. **Código de observación:** capturar la colección con `repeatOnLifecycle(Lifecycle.State.STARTED)` en ambos Fragments.

### Evidencia técnica

1. Captura de la terminal con `BUILD SUCCESSFUL` y `23 tests successful`.
2. Captura del HTML de pruebas mostrando 23 pruebas, 0 fallos y 0 omitidas.
3. Captura del archivo APK generado si el entorno de entrega permite mostrar la ruta de salida.
4. Captura de Logcat mostrando la navegación de filas, si se requiere, sin contenido privado o datos personales.

## Explicación oral recomendada

Para explicar la Actividad 2 se puede decir: “Se conservó la pantalla Compose inicial y se creó el flujo con `NavHostFragment`. El grafo inicia en la lista de plantas y contiene una acción hacia el detalle. Como los registros tienen identificadores únicos, al seleccionar una fila se envía el `plantId` mediante SafeArgs; también se incluye `cropId` como dato opcional asociado. Navigation conserva el destino anterior en el stack, por lo que el regreso funciona sin crear una Activity adicional.”

Para explicar la Actividad 3 se puede decir: “Los ViewModels separaron el estado de la interfaz del ciclo de vida de las vistas. Exponen `StateFlow` inmutable con carga, éxito y error, y los Fragmentos observan ese estado mediante `repeatOnLifecycle(STARTED)`. El detalle recibe el argumento tipado mediante `navArgs`, consulta el repositorio mock y conserva el estado al rotar sin recargar el mismo identificador innecesariamente. Los ViewModels no mantienen Views ni Fragments.”

## Archivos principales modificados

- `app/build.gradle.kts`
- `build.gradle.kts`
- `gradle/libs.versions.toml`
- `app/src/main/res/navigation/nav_graph.xml`
- `app/src/main/res/layout/activity_main_list.xml`
- `app/src/main/res/layout/fragment_main_list.xml`
- `app/src/main/res/layout/fragment_details.xml`
- `app/src/main/java/com/example/agroclima/ui/MainListActivity.kt`
- `app/src/main/java/com/example/agroclima/ui/MainListFragment.kt`
- `app/src/main/java/com/example/agroclima/ui/DetailsFragment.kt`
- `app/src/main/java/com/example/agroclima/ui/viewmodel/PlantListViewModel.kt`
- `app/src/main/java/com/example/agroclima/ui/viewmodel/PlantDetailViewModel.kt`
- `app/src/main/java/com/example/agroclima/data/repository/PlantRepository.kt`
- `app/src/test/java/com/example/agroclima/PlantRepositoryTest.kt`

## Limitaciones actuales

- Faltan capturas manuales de rotación y del estado de error, aunque la rotación ya está implementada en el ViewModel.
- El repositorio es mock y no existe persistencia después de muerte del proceso para datos editables.
- La aplicación todavía contiene `DetailsActivity` como implementación heredada. No se usa en el flujo implementado desde Navigation; conservarla evita borrar código y puede retirarse en una limpieza posterior si el equipo confirma que ya no existe otro uso.

## Correcciones verificadas en el dispositivo

Durante la ejecución física se identificaron dos causas reales de cierre:

1. `MainListActivity` heredaba de `ComponentActivity`. `NavHostFragment` requiere una `FragmentActivity`, por lo que inflar `FragmentContainerView` lanzaba `UnsupportedOperationException`. Se cambió la base a `FragmentActivity`.
2. `PlantDetailViewModel` exigía `SavedStateHandle` en su constructor, pero el factory predeterminado intentaba construirlo sin la fábrica adecuada y lanzaba `NoSuchMethodException`. Se reemplazó por un constructor compatible con `by viewModels()` y se pasó `plantId` desde `navArgs` mediante `loadPlant()`.

Después de ambas correcciones, la navegación inicial, la lista, el detalle y el regreso fueron ejecutados en el dispositivo físico. Los mensajes `Mismatch between current collecting` y `TransitionChain` pertenecen al sistema de transición de MIUI/Android; no son la causa del crash una vez eliminadas las excepciones reales de AgroClima.

La ejecución física fue realizada en un dispositivo Android conectado mediante `adb`. Se verificaron navegación inicial, apertura de una fila, detalle y regreso. Las capturas obtenidas están guardadas en `docs/screenshots`.
