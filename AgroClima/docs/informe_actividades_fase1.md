# Informe del laboratorio: actividades 1, 2 y 3

## Introducción

Este informe describe la implementación que se encuentra en la rama del proyecto AgroClima. Las actividades 1 y 2 fueron realizadas previamente por un compañero; la explicación se basa en la revisión del código disponible. La actividad 3 documenta el tema verde, los estilos y el modo oscuro incorporados al proyecto.

## Actividad 1: mejora de layouts

### Qué se hizo

La pantalla de detalle organiza sus campos con un `RelativeLayout` dentro de un `ScrollView`. Los elementos se posicionan respecto a otros elementos mediante atributos como `layout_below`, `layout_alignBaseline`, `layout_alignParentStart` y `layout_alignParentEnd`. Por ejemplo, cada etiqueta se coloca debajo de un divisor y su valor se alinea con la etiqueta o con el borde final de la pantalla. Los divisores también se ubican debajo de los campos correspondientes.

El layout está en [activity_details.xml](../app/src/main/res/layout/activity_details.xml). Contiene el título, nombre, descripción, tipo, edad, estado de salud, ubicación e identificadores de cultivo y especie. El `ScrollView` permite recorrer el contenido cuando no cabe en la pantalla.

No se reemplazaron todos los `LinearLayout`: [activity_main_list.xml](../app/src/main/res/layout/activity_main_list.xml) mantiene un contenedor vertical para el título y el `RecyclerView`, y [item_plant.xml](../app/src/main/res/layout/item_plant.xml) mantiene los datos de cada planta en una columna. En esos casos el orden lineal es directo y apropiado; `RelativeLayout` se usa donde las relaciones entre campos aportan flexibilidad.

### Por qué ayuda

- Permite definir relaciones entre vistas en vez de depender únicamente de una secuencia lineal.
- Facilita ajustar la posición de cada campo cuando cambian el texto o la estructura del detalle.
- El `ScrollView` mantiene accesibles todos los datos en pantallas pequeñas.
- Mantener `LinearLayout` en estructuras simples evita complejidad innecesaria.

## Actividad 2: implementación de listas

### RecyclerView implementado

La pantalla de plantas usa un `RecyclerView` vertical. La configuración está en [MainListActivity.kt](../app/src/main/java/com/example/agroclima/ui/MainListActivity.kt): asigna un `LinearLayoutManager`, conecta el adaptador, agrega un divisor entre filas y entrega los datos mock mediante `submitList`.

Los datos de ejemplo están definidos en [PlantMockData.kt](../app/src/main/java/com/example/agroclima/data/mock/PlantMockData.kt). `allPlants` contiene ocho instancias de `Plant`, con nombres, descripciones, edades, ubicación, estado de salud y relaciones opcionales con cultivos y especies. Estos datos permiten probar la interfaz sin depender de un servidor o una base de datos.

El adaptador personalizado es [PlantAdapter.kt](../app/src/main/java/com/example/agroclima/ui/viewmodel/adapter/PlantAdapter.kt). Hereda de `ListAdapter`, crea y enlaza elementos mediante `ViewHolder`, y usa `DiffUtil.ItemCallback` para comparar los identificadores y el contenido de las plantas. Cada fila muestra nombre, descripción y estado de salud. La estructura visual de cada fila está en [item_plant.xml](../app/src/main/res/layout/item_plant.xml).

Al tocar una fila, se abre `DetailsActivity` y se envía el identificador de la planta. [DetailsActivity.kt](../app/src/main/java/com/example/agroclima/ui/DetailsActivity.kt) busca el registro en los datos mock y presenta sus campos en la pantalla de detalle. El divisor entre filas está implementado en [BetweenItemsDivider.kt](../app/src/main/java/com/example/agroclima/ui/viewmodel/BetweenItemsDivider.kt).

### Beneficios

- `RecyclerView` reutiliza las vistas visibles durante el desplazamiento, lo que reduce trabajo y uso de memoria frente a crear una vista nueva para cada elemento.
- `ViewHolder` conserva las referencias a las vistas de una fila.
- `ListAdapter` y `DiffUtil` calculan qué elementos cambiaron al actualizar la lista.
- La navegación desde una fila hasta su detalle demuestra el uso de los datos en más de una pantalla.

### Requisito ListView pendiente

En el código revisado no se encontró un widget Android `ListView` ni un `ArrayAdapter`. La lista que se muestra en la aplicación está implementada con `RecyclerView`. Aunque [CollectionsDemo.kt](../app/src/main/java/com/example/agroclima/demo/CollectionsDemo.kt) demuestra operaciones con colecciones Kotlin (`List`, `MutableList` y `Map`), eso no equivale a mostrar datos en un `ListView`.

Por tanto, el requisito obligatorio de `RecyclerView` sí está implementado, pero la tarea específica de mostrar datos mock en un `ListView` no aparece cumplida en esta versión. Conviene añadir un `ListView` con un adaptador en una pantalla de demostración, o confirmar con el docente que acepta `RecyclerView` como sustituto. No se debe presentar una captura de `RecyclerView` como evidencia de un `ListView`.

## Actividad 3: temas y estilos

### Tema y estilos reutilizables

El tema `Theme.AgroClima` y los estilos tipográficos están definidos en [styles.xml](../app/src/main/res/values/styles.xml). El tema centraliza el color de acento, controles, fondo, barras del sistema y color de texto predeterminado. También se definieron estilos para título, subtítulo, cuerpo y texto secundario:

| Estilo | Uso | Tamaño |
| --- | --- | --- |
| `TextAppearance.AgroClima.Title` | Títulos de pantalla | 24 sp, negrita |
| `TextAppearance.AgroClima.Subtitle` | Nombre o subtítulo destacado | 18 sp, negrita |
| `TextAppearance.AgroClima.Body` | Texto descriptivo y valores | 14 sp |
| `TextAppearance.AgroClima.Caption` | Etiquetas y texto secundario | 12 sp |

Estos estilos se aplican en las pantallas de lista, detalle y fila de planta. Los colores de los divisores y del fondo de componentes también se referencian como recursos, en lugar de repetirse como valores directos en cada vista.

### Paleta de colores y modo oscuro

La paleta clara está en [colors.xml](../app/src/main/res/values/colors.xml) y su alternativa oscura en [values-night/colors.xml](../app/src/main/res/values-night/colors.xml). Android selecciona los recursos `values-night` cuando el dispositivo está en modo oscuro. El tema oscuro está en [values-night/styles.xml](../app/src/main/res/values-night/styles.xml).

| Rol | Modo claro | Modo oscuro |
| --- | --- | --- |
| Verde principal | `#228B22` | `#81C784` |
| Verde secundario | `#6B8E23` | `#C5DDA6` |
| Fondo | `#F4F8F1` | `#121812` |
| Superficie | `#FFFFFF` | `#1D271F` |
| Texto principal | `#1D2B1F` | `#E5EDE4` |
| Texto secundario | `#617064` | `#AAB8AA` |
| Divisor | `#D8E2D6` | `#344237` |

La pantalla inicial está hecha con Jetpack Compose, por lo que también tiene un tema propio en [Theme.kt](../app/src/main/java/com/example/agroclima/ui/theme/Theme.kt), una paleta en [Color.kt](../app/src/main/java/com/example/agroclima/ui/theme/Color.kt) y tipografía en [Type.kt](../app/src/main/java/com/example/agroclima/ui/theme/Type.kt). El tema Compose sigue el modo del sistema y no usa colores dinámicos del dispositivo, para conservar el verde definido para AgroClima.

### Por qué ayuda

- Un cambio de color o tipografía se puede mantener desde recursos compartidos, evitando diferencias entre pantallas.
- Los colores de texto y fondo se adaptan al modo claro u oscuro para conservar legibilidad.
- Los estilos reutilizables reducen atributos duplicados en los layouts.
- La paleta conecta visualmente la pantalla inicial, la lista y el detalle.

## Revisión y retrospectiva SCRUM

El código fuente permite revisar funcionalidades, pero no registra por sí mismo acuerdos, dificultades o decisiones de una reunión SCRUM. Completen esta sección con lo que el equipo realmente revisó; no inventen resultados ni compromisos.

| Pregunta para la retrospectiva | Respuesta del equipo |
| --- | --- |
| ¿Qué se completó durante la fase? | Completar con el estado real de las actividades 1, 2 y 3. |
| ¿Qué funcionó bien en la colaboración? | Completar con ejemplos concretos. |
| ¿Qué dificultad o bloqueo se presentó? | Completar o indicar que no hubo bloqueos. |
| ¿Qué se mejorará en la siguiente iteración? | Completar con una acción concreta. |
| ¿Quién se responsabiliza y para cuándo? | Indicar responsable y fecha acordados. |

Como resultado de la revisión técnica actual, anoten el `ListView` como pendiente de confirmar o implementar, salvo que el equipo tenga otra evidencia verificable.

## Evidencias recomendadas para la entrega

1. **Pantalla de lista:** captura del emulador mostrando varias plantas y, si es posible, otra captura después de desplazarse para demostrar el scroll.
2. **Detalle de planta:** captura de una fila abierta y de los datos que aparecen en la pantalla de detalle.
3. **Layout relativo:** captura del editor XML o del código de `activity_details.xml` donde se vean `RelativeLayout`, `layout_below` y las alineaciones entre vistas.
4. **Adaptador:** captura del `PlantAdapter.kt` donde se vean `ViewHolder`, el enlace de datos y la comparación de `DiffUtil`.
5. **Tema claro y oscuro:** capturas de la misma pantalla con el modo claro y oscuro activados en el emulador; los colores oscuros deben verse en fondo y texto, no solo en la barra del sistema.
6. **Recursos visuales:** captura de `styles.xml`, `colors.xml` y la carpeta de recursos `values-night`.
7. **ListView, si se completa:** captura de la pantalla que realmente use un widget `ListView` y del adaptador que lo alimenta. La implementación actual de `RecyclerView` no sirve para demostrar este punto.
8. **Compilación:** captura de la terminal con `./gradlew :app:assembleDebug` finalizando con `BUILD SUCCESSFUL`.
9. **SCRUM:** captura del tablero, revisión o retrospectiva del equipo, junto con los acuerdos y responsables que realmente se definieron.

## Validación técnica

La versión documentada se compiló con el comando:

```bash
./gradlew :app:assembleDebug
```

El resultado fue `BUILD SUCCESSFUL`. Esta validación confirma que el proyecto compila; no reemplaza la evidencia visual de ejecución ni la demostración del requisito `ListView` pendiente.