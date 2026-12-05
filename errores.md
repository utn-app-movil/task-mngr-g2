### Problema 1: PeopleApiService no reconocido

**Archivo:** `RetrofitClient.kt`

**Error:** `Unresolved reference: PeopleApiService`.

**Causa:** Retrofit intenta crear una instancia de una interfaz que no está disponible en el paquete correspondiente.

**Solución:** Verificar la existencia de `PeopleApiService` y crear o corregir su definición para permitir el consumo del endpoint de personas.


### Problema 2: PeopleApiService no reconocido en el repositorio

**Archivo:** `PeopleRepositoryImpl.kt`

**Error:** `Unresolved reference: PeopleApiService`.

**Causa:** El repositorio utilizaba la interfaz `PeopleApiService`, pero faltaba importar la clase desde el paquete `data.remote`.

**Solución aplicada:** Se agregó el import correspondiente:

```kotlin
import cr.ac.utn.taskmanager.data.remote.PeopleApiService
```




### Problema 3: Unresolved reference 'data'

**Archivo:** `ApiResponse.kt`

**Error:** `Unresolved reference: data`.

**Causa:** El modelo `ApiResponse` declaraba la propiedad `datas`, mientras que el repositorio intentaba acceder a `data`.

**Solución aplicada:** Se cambió el nombre de la propiedad `datas` a `data` para coincidir con la estructura JSON de la API REST.

**Resultado esperado:** El repositorio puede acceder correctamente a los datos recibidos mediante `response.body()?.data`.


### Problema 4: Unresolved reference 'datas'

**Archivo:** `TaskRemoteRepository.kt`

**Error:** `Unresolved reference: datas`.

**Causa:** Después de corregir el modelo `ApiResponse`, el repositorio todavía utilizaba el nombre anterior de la propiedad.

**Solución aplicada:** Se actualizaron las referencias de `datas` a `data` para mantener consistencia con el modelo de respuesta de la API REST.


### Problema 5: Unresolved reference 'peopleRepository'

**Archivo:** `PeopleViewModel.kt` y `TaskManagerApp.kt`

**Error:** `Unresolved reference: peopleRepository`.

**Causa:** El ViewModel intentaba acceder a un repositorio de personas que no estaba declarado en la clase `TaskManagerApp`.

**Solución aplicada:** Se agregó la propiedad `peopleRepository`, utilizando `PeopleRepositoryImpl` y `RetrofitClient.peopleApiService` para conectar el ViewModel con el servicio REST.


### Problema 6: La aplicación continúa utilizando persistencia local

**Archivo:** `TaskManagerApp.kt`

**Problema encontrado:** La propiedad `taskRepository` estaba conectada a `TaskRoomRepository`, por lo que las operaciones de tareas continuaban utilizando la base de datos local.

**Causa:** No se había configurado el repositorio remoto como implementación principal.

**Solución aplicada:** Se modificó la inyección de `taskRepository` para utilizar `TaskRemoteRepository` mediante `RetrofitClient.taskApiService`.


### Problema 7: Endpoints HTTP sin rutas definidas

**Archivo:** `TaskApiService.kt`

**Error:** `Missing either @POST URL or @Url parameter`.

**Causa:** Los métodos de Retrofit tenían las anotaciones `@GET("")`, `@POST("")`, `@PUT("")` y `@DELETE("")` sin las rutas correspondientes.

**Solución aplicada:** Se configuraron las rutas de los endpoints de tareas y métricas de acuerdo con la documentación de la API REST.

### Problema 8: Estado inicial incorrecto al crear tareas

**Archivo:** `TaskViewModel.kt`

**Método:** `saveTask()`

**Error:** Las tareas nuevas se estaban creando automáticamente con el estado `COMPLETED` en lugar de `PENDING`.

**Causa:** En el método `saveTask()` se asignaba incorrectamente `TaskStatus.COMPLETED` al construir la nueva tarea.

**Solución aplicada:** Se cambió el estado inicial a `TaskStatus.PENDING`, para cumplir con el requisito de que todas las tareas nuevas se creen como pendientes.

**Código corregido:**
```kotlin
status = TaskStatus.PENDING
```


### Problema 9: Manejo incorrecto de errores en las consultas de tareas

**Archivo:** `TaskRemoteRepository.kt`

**Métodos:** `getTasksByStatus()` y `getEligibleParentTasks()`.

**Problema encontrado:** Cuando la API REST devolvía un error HTTP o ocurría una excepción, el repositorio retornaba una lista vacía mediante `emptyList()`, ocultando el problema real.

**Causa:** El manejo de errores convertía los fallos de conexión y las respuestas HTTP no exitosas en listas vacías, haciendo parecer que no existían tareas.

**Solución aplicada:** Se modificaron ambos métodos para propagar las excepciones cuando la API devuelve una respuesta no exitosa, utilizando `parseErrorResponse()` para obtener el mensaje del servidor.

### Problema 10: Datos de la tarea enviados incorrectamente desde TaskActivity

**Archivo:** `TaskActivity.kt`

**Método:** `saveTask()`

**Problema encontrado:**

Al intentar guardar una tarea, la API indicaba que el título era obligatorio, aunque el usuario lo había ingresado en el formulario. Además, algunos valores como el estado, la prioridad y la persona asignada estaban definidos de forma fija, sin tomar en cuenta las selecciones realizadas por el usuario.

**Causa:**

El método `saveTask()` no estaba obteniendo correctamente los datos ingresados y seleccionados en los componentes de la interfaz.

**Solución aplicada:**

Se modificó la obtención de los datos para utilizar los valores reales del formulario:

- El título se obtiene de `txtTitle`.
- El estado se obtiene del Spinner de estados.
- La prioridad se obtiene del Spinner de prioridades.
- La persona asignada se obtiene del Spinner de responsables.

**Código corregido:**

```kotlin
val title = txtTitle.text.toString().trim()
val selectedStatus = availableStatusList[spStatus.selectedItemPosition]
val selectedPriority = spPriority.selectedItem as TaskPriority
val selectedAssignee = spAssignTo.selectedItem.toString()


