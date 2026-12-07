# Informe: permisos en tiempo de ejecución y acceso a la cámara

## Propósito y alcance

Este documento describe las actividades de permisos y cámara implementadas en la aplicación móvil AgroClima. La funcionalidad permite solicitar acceso a la cámara cuando el usuario decide tomar una fotografía, mostrar una vista previa, guardar la imagen en el espacio privado de la aplicación y verla en la misma pantalla de captura.

La implementación usa **CameraX**, no un `Intent` hacia otra aplicación. Por eso AgroClima controla el acceso directo al hardware y necesita declarar y solicitar `CAMERA` en tiempo de ejecución. Las fotografías se guardan en el almacenamiento interno privado de la app; no se solicitan permisos de almacenamiento.

## Actividad 1: permisos en tiempo de ejecución

### Permisos identificados

| Permiso | ¿Se usa? | Tipo y motivo |
| --- | --- | --- |
| `android.permission.CAMERA` | Sí | Permiso peligroso. CameraX accede directamente a la cámara; Android exige autorización del usuario en tiempo de ejecución. |
| `android.permission.INTERNET` | No | La versión documentada no realiza solicitudes de red. Si se integra un servicio remoto en el futuro, se debe declarar `INTERNET`; es un permiso normal de instalación y no muestra un diálogo de permiso en tiempo de ejecución. |
| Permisos de almacenamiento | No | Las imágenes se escriben en `filesDir/photos`, directorio privado de la aplicación. No se necesita acceso al almacenamiento compartido. |

La declaración de cámara y la indicación de que el hardware es opcional están en [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml):

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature
    android:name="android.hardware.camera"
    android:required="false" />
```

El hardware se marca como opcional para que la instalación no dependa de que el dispositivo tenga cámara. Si CameraX no puede iniciar, se muestra un mensaje en vez de cerrar la aplicación.

### Cuándo se solicita

La aplicación **no** muestra el diálogo del sistema al abrirse. El usuario primero elige **Tomar fotografía** desde la pantalla de la lista; la solicitud se presenta desde la pantalla de cámara cuando pulsa **Conceder permiso**. El botón de la lista se define en [`fragment_main_list.xml`](../app/src/main/res/layout/fragment_main_list.xml) y abre [`CameraActivity.kt`](../app/src/main/java/com/example/agroclima/ui/CameraActivity.kt) desde [`MainListFragment.kt`](../app/src/main/java/com/example/agroclima/ui/MainListFragment.kt).

La pantalla utiliza la API moderna `ActivityResultContracts.RequestPermission`, que registra el resultado junto al ciclo de vida de la actividad:

```kotlin
private val cameraPermissionLauncher =
    registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            bindCamera()
        } else {
            showPermissionRequired()
        }
    }
```

Antes de abrir CameraX se comprueba el estado actual. Si Android concede el permiso, se enlaza la cámara; si no, se conserva disponible el resto de la app y se ofrece una acción para volver a solicitarlo.

### Denegación, explicación y revocación

- En la primera entrada se explica que la cámara solo se necesita para capturar una imagen.
- Si Android permite volver a preguntar, se muestra una explicación con las opciones **Continuar** y **Ahora no** antes de repetir la solicitud.
- Si el usuario denegó el permiso permanentemente, la acción disponible abre los ajustes de la aplicación para habilitarlo manualmente.
- Al regresar desde Ajustes, `onResume()` vuelve a comprobar el permiso. Si fue concedido, inicializa CameraX; si fue revocado, detiene el enlace a la cámara, deshabilita la captura y muestra el estado correspondiente.
- Si el usuario no concede el permiso, puede volver a la lista y usar las demás funciones. No se inicia una captura sin autorización.

El chequeo central y la acción para volver a pedir permiso están en [`CameraActivity.kt`](../app/src/main/java/com/example/agroclima/ui/CameraActivity.kt):

```kotlin
private fun hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private fun launchCameraPermissionRequest() {
    permissionWasRequested = true
    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
}
```

La elección de la acción —volver a solicitar o abrir Ajustes— se basa en `shouldShowRequestPermissionRationale()` y en si ya hubo una solicitud. La actividad también verifica el permiso al reanudarse; no asume que una autorización anterior siga vigente para siempre.

### Por qué no se declara `INTERNET`

El manifiesto actual y las funcionalidades revisadas no contienen llamadas HTTP ni consumo de un servicio remoto. Agregar el permiso sin una función de red sería innecesario. Además, `INTERNET` no es un permiso peligroso que se solicite mediante el diálogo de ejecución: Android lo concede como permiso normal al instalar. Esta decisión debe revisarse si una versión futura sincroniza cultivos o fotografías con un servidor.

## Actividad 2: acceso a la cámara y captura de imágenes

### Flujo de usuario

1. En la lista de plantas, el usuario toca **Tomar fotografía**.
2. AgroClima presenta la pantalla de cámara. Si falta autorización, el usuario puede concederla o continuar sin ella.
3. Con autorización, CameraX enlaza la cámara trasera con el ciclo de vida de `CameraActivity` y muestra la vista previa.
4. Al tocar **Capturar fotografía**, la imagen se escribe en un archivo JPEG dentro del directorio privado de AgroClima.
5. La fotografía guardada aparece debajo de la vista previa en la misma pantalla.

La pantalla y los controles están en [`activity_camera.xml`](../app/src/main/res/layout/activity_camera.xml). La integración de CameraX se añade desde el catálogo de versiones [`libs.versions.toml`](../gradle/libs.versions.toml) y las dependencias se declaran en [`app/build.gradle.kts`](../app/build.gradle.kts).

### Inicio y ciclo de vida de CameraX

`ProcessCameraProvider` obtiene el proveedor de cámara. `Preview` alimenta el `PreviewView`, e `ImageCapture` se enlaza a la actividad para que CameraX gestione el uso y la liberación del hardware conforme al ciclo de vida:

```kotlin
provider.bindToLifecycle(
    this,
    CameraSelector.DEFAULT_BACK_CAMERA,
    preview,
    capture
)
```

Si el dispositivo no puede iniciar la cámara, la actividad registra el error y muestra un mensaje en pantalla. El permiso se vuelve a verificar antes del enlace y al regresar a primer plano.

### Guardado privado y presentación de la imagen

Cada captura crea un archivo con nombre único bajo `filesDir/photos`. Esta ubicación es exclusiva de la aplicación y no publica la imagen en la galería del dispositivo:

```kotlin
val photoDirectory = File(filesDir, PHOTOS_DIRECTORY)
val photoFile = File(photoDirectory, "photo_${UUID.randomUUID()}.jpg")
val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
```

Cuando CameraX confirma que el archivo se guardó, la ruta se conserva como la última fotografía y se carga en el `ImageView`. Si la captura falla, se elimina el archivo parcial, se registra el error y se informa al usuario.

```kotlin
override fun onImageSaved(output: ImageCapture.OutputFileResults) {
    latestPhotoPath = photoFile.absolutePath
    showCapturedPhoto(photoFile.absolutePath)
    captureButton.isEnabled = true
}
```

No se necesita `FileProvider` porque el archivo no se comparte con otra aplicación: permanece dentro del almacenamiento privado y se muestra desde la propia pantalla de cámara.

### Orientación y restauración

CameraX enlaza la vista previa a la actividad y maneja la orientación del dispositivo. Para que la última imagen siga visible al recrearse la pantalla —por ejemplo, tras un cambio de orientación—, la actividad guarda la ruta local junto con el estado del permiso en `onSaveInstanceState()` y la restaura en `onCreate()` si el archivo todavía existe.

La fotografía permanece en el directorio privado hasta que se borren los datos de la app o se desinstale. La ruta de la última fotografía se conserva como estado de la pantalla; esta implementación **no** asocia las imágenes a una planta ni crea una galería persistente.

## Archivos modificados y responsabilidad

| Archivo | Cambio |
| --- | --- |
| [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml) | Declara `CAMERA`, deja opcional el hardware y registra la pantalla de cámara. |
| [`CameraActivity.kt`](../app/src/main/java/com/example/agroclima/ui/CameraActivity.kt) | Solicita y verifica el permiso, gestiona denegación/Ajustes, enlaza CameraX, captura, guarda y muestra la fotografía y restaura el estado. |
| [`activity_camera.xml`](../app/src/main/res/layout/activity_camera.xml) | Define el mensaje de permiso, botón de autorización, vista previa, imagen capturada y botón de captura. |
| [`MainListFragment.kt`](../app/src/main/java/com/example/agroclima/ui/MainListFragment.kt) | Navega a la pantalla de cámara desde la lista. |
| [`fragment_main_list.xml`](../app/src/main/res/layout/fragment_main_list.xml) | Agrega el botón para abrir la cámara. |
| [`strings.xml`](../app/src/main/res/values/strings.xml) | Centraliza en español los textos, mensajes de permiso y errores de esta funcionalidad. |
| [`libs.versions.toml`](../gradle/libs.versions.toml) y [`app/build.gradle.kts`](../app/build.gradle.kts) | Declaran CameraX y sus componentes `core`, `camera2`, `lifecycle` y `view`. |

## Pruebas manuales recomendadas

Ejecutar la aplicación en un emulador con cámara virtual configurada o en un dispositivo físico:

| Caso | Procedimiento | Resultado esperado |
| --- | --- | --- |
| Primera solicitud | Abrir la lista, tocar **Tomar fotografía** y luego **Conceder permiso**. | Android muestra el diálogo de `CAMERA`; al permitir, aparece la vista previa. |
| Captura | Tocar **Capturar fotografía**. | Aparece la última imagen en la pantalla y el archivo queda en el almacenamiento privado de la app. |
| Denegación | Denegar el permiso y volver a la lista. | Se muestra una explicación; la captura queda desactivada y la lista sigue funcionando. |
| Denegación permanente | Denegar y volver a intentar cuando Android ya no ofrece el diálogo. | AgroClima ofrece abrir los Ajustes de la aplicación; al habilitar el permiso y volver, puede iniciar la cámara. |
| Revocación | Conceder, ir a Ajustes del sistema, revocar `Cámara` y regresar. | AgroClima comprueba de nuevo el permiso y no intenta capturar sin autorización. |
| Cambio de orientación | Conceder el permiso, capturar y rotar el dispositivo. | CameraX actualiza la vista previa y la última imagen se restaura si el archivo existe. |
| Dispositivo sin cámara | Ejecutar en un dispositivo/emulador sin hardware de cámara disponible. | La aplicación no debe cerrarse; se informa que no fue posible iniciar la cámara. |



## Verificación de compilación

Desde la carpeta `AgroClima`, ejecutar:

```bash
./gradlew :app:assembleDebug
```

La compilación de esta implementación terminó con `BUILD SUCCESSFUL`. Esta comprobación valida compilación y recursos, pero las capturas y los casos de permisos/cámara deben verificarse ejecutando la app en un dispositivo o emulador.
