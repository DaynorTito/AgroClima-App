# Actividad 3: Base de datos Room

## Objetivo y alcance

La Actividad 3 incorpora persistencia local para los datos estructurados que ya existen en AgroClima: `Crop` y `Plant`. Antes del cambio, `PlantRepository` devolvía datos mock en memoria; al cerrar el proceso no había una fuente local que conservara las consultas.

La solución mantiene la UI y el flujo de navegación existentes, pero sustituye el origen de datos del listado y del detalle por Room. Los modelos de dominio siguen independientes de Android y Room; el repositorio realiza el mapeo entre ambos límites.

## Diseño de entidades y relación

`CropEntity` representa los campos de `Crop`. `PlantEntity` conserva los campos del modelo `Plant`, incluido `health`, que se guarda como texto para evitar acoplar la base al ordinal de un `enum`.

Una planta puede pertenecer a un cultivo o ser independiente. Por eso `cropId` es nullable y está respaldado por una clave foránea. La relación es de uno a muchos: un cultivo puede tener varias plantas. Si se elimina el cultivo, `ON DELETE SET NULL` conserva la planta y la deja sin cultivo, en lugar de borrar información útil.

```kotlin
@Entity(
    tableName = "plants",
    foreignKeys = [
        ForeignKey(
            entity = CropEntity::class,
            parentColumns = ["id"],
            childColumns = ["cropId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("cropId")]
)
data class PlantEntity(
    @PrimaryKey val id: String,
    val name: String,
    val cropId: String?,
    val health: String
)
```

Para consultas que requieren ambos lados de la relación se define `PlantWithCrop`; Room la carga dentro de una transacción.

```kotlin
data class PlantWithCrop(
    @Embedded val plant: PlantEntity,
    @Relation(parentColumn = "cropId", entityColumn = "id")
    val crop: CropEntity?
)
```

## DAO y operaciones

`CropDao` y `PlantDao` ofrecen observación reactiva, búsqueda por ID, inserción o actualización mediante `@Upsert`, eliminación y conteo. Las consultas `Flow` hacen que Room vuelva a emitir los datos después de cada escritura, manteniendo sincronizada la lista.

```kotlin
@Transaction
@Query("SELECT * FROM plants ORDER BY name")
fun observeAllWithCrop(): Flow<List<PlantWithCrop>>

@Upsert
suspend fun upsert(plant: PlantEntity)

@Query("DELETE FROM plants WHERE id = :plantId")
suspend fun deleteById(plantId: String)
```

## Base de datos y repositorio

`AgroClimaDatabase` registra las entidades en una base llamada `agroclima.db` y mantiene una instancia singleton en el proceso. La versión inicial del esquema es `1`; se exporta el esquema generado para que futuras modificaciones puedan incluir migraciones explícitas. No se usa `fallbackToDestructiveMigration`, porque borrar toda la base al actualizar sería contrario al objetivo de persistencia.

```kotlin
@Database(entities = [CropEntity::class, PlantEntity::class], version = 1, exportSchema = true)
abstract class AgroClimaDatabase : RoomDatabase() {
    abstract fun cropDao(): CropDao
    abstract fun plantDao(): PlantDao
}
```

`PlantRepository` expone las consultas como modelos de dominio y agrupa las escrituras. Los datos mock actuales se insertan una sola vez para que una instalación nueva tenga contenido demostrable. Un marcador en preferencias evita volver a sembrarlos cuando el usuario elimine los registros; así una lista vacía también persiste tras volver a iniciar la app.

```kotlin
fun observePlants(): Flow<List<Plant>> = database.plantDao()
    .observeAllWithCrop()
    .map { rows -> rows.map { it.plant.toDomain() } }

suspend fun savePlant(plant: Plant) =
    database.plantDao().upsert(plant.toEntity())
```

## Integración con la UI

`PlantListViewModel` y `PlantDetailViewModel` son `AndroidViewModel`, construyen el repositorio desde la aplicación y consumen sus `Flow` dentro de `viewModelScope`. Mantienen los estados `Loading`, `Success` y `Error` que ya observan los fragments. El detalle escucha el registro por `plantId`, de modo que muestra información persistida y reacciona si se actualiza.

El listado sigue usando `RecyclerView` y `PlantAdapter`; no se cambió la navegación SafeArgs. También quedan disponibles en el ViewModel operaciones para guardar y borrar plantas y cultivos, que futuras pantallas de edición pueden invocar.

## Consistencia y funcionamiento offline

- Cultivos y plantas viven en SQLite y permanecen tras cerrar el proceso.
- Las escrituras y el sembrado inicial son suspendidos; no bloquean el hilo principal.
- La clave foránea impide asociar una planta a un cultivo inexistente y establece el comportamiento al borrar un cultivo.
- Los datos de cuidado actuales (descripción, tipo, edad, estado de salud y ubicación) quedan disponibles desde Room sin conexión.
- Room y los `ViewModel` mantienen una sola fuente de datos durante cambios de configuración; los `Flow` vuelven a emitir el estado almacenado.

La app actual no contiene un modelo de pronóstico, consulta meteorológica ni flujo de alertas. Por eso esta actividad no inventa campos meteorológicos ni presenta una caché que la UI no puede alimentar. Para persistir el último pronóstico cuando se integre esa funcionalidad, se deberá definir su modelo real y añadir su entidad, DAO y política de caducidad; lo mismo aplica a alertas. La infraestructura Room queda lista para incorporar esas tablas.

## Pruebas

Las pruebas unitarias verifican que los mapeos conservan todos los campos de `Crop` y `Plant`, incluida una planta con `cropId == null`. `AgroClimaDatabaseTest` usa Room en Android para comprobar:

1. Alta y consulta de una planta con su cultivo relacionado.
2. Actualización y eliminación de plantas.
3. Eliminación del cultivo dejando la planta existente con `cropId` nulo.
4. Persistencia de registros al cerrar y volver a abrir el archivo SQLite.

Comandos de validación:

```bash
./gradlew :app:compileDebugKotlin
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

Resultado disponible en esta sesión: compilación y pruebas unitarias exitosas. Las instrumentadas compilaron, pero el dispositivo canceló la instalación del APK de pruebas con `INSTALL_FAILED_USER_RESTRICTED` antes de iniciar los tests. Las capturas de pantalla de ejecución se añadirán cuando el dispositivo permita instalar la aplicación debug.

## Archivos de implementación

- [CropEntity](../app/src/main/java/com/example/agroclima/data/local/CropEntity.kt)
- [PlantEntity y la clave foránea](../app/src/main/java/com/example/agroclima/data/local/PlantEntity.kt)
- [Proyección PlantWithCrop](../app/src/main/java/com/example/agroclima/data/local/PlantWithCrop.kt)
- [DAO](../app/src/main/java/com/example/agroclima/data/local/AgroClimaDao.kt)
- [Room Database](../app/src/main/java/com/example/agroclima/data/local/AgroClimaDatabase.kt)
- [Mapeos de entidades](../app/src/main/java/com/example/agroclima/data/local/EntityMappers.kt)
- [Repositorio](../app/src/main/java/com/example/agroclima/data/repository/PlantRepository.kt)
- [ViewModel del listado](../app/src/main/java/com/example/agroclima/ui/viewmodel/PlantListViewModel.kt)
- [ViewModel del detalle](../app/src/main/java/com/example/agroclima/ui/viewmodel/PlantDetailViewModel.kt)
- [Pruebas instrumentadas de base de datos](../app/src/androidTest/java/com/example/agroclima/AgroClimaDatabaseTest.kt)

## Capturas disponibles

Las capturas de lista y detalle que ya estaban en el repositorio muestran la UI que sigue usando la aplicación después de integrar Room. Se incluyen como evidencia visual de la presentación de los datos; fueron tomadas antes de esta implementación y, por tanto, no demuestran por sí solas su origen persistente.

![Lista de plantas de AgroClima](screenshots/lista.png)

![Detalle de planta de AgroClima](screenshots/detalle.png)

La captura de ejecución posterior a Room y la verificación visual tras reiniciar quedan pendientes porque el dispositivo conectado rechazó la instalación ADB con `INSTALL_FAILED_USER_RESTRICTED`. La persistencia está cubierta por la prueba instrumentada que cierra y vuelve a abrir el archivo de Room; su ejecución requiere habilitar la instalación de APK por USB en el dispositivo.