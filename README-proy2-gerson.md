# Proyecto 2 en clase - API 

**Nombre:** Gerson Sosa

**Rama:** proy2-gerson

## Errores encontrados y cambios 

### 1. Faltaba el archivo PeopleApiService


**Problema:** No existía la interfaz `PeopleApiService`, entonces el proyecto no compilaba y salían errores en varios archivos.

**Solución:** Creé `PeopleApiService.kt` con `GET api/people` y `GET api/people/{id}`, igual que `ProductApiService`.

Error:

![Error](docs/img/01-people-error.png)

Solución:

![Solución](docs/img/01-people-solucion.png)

### 2. `datas` en lugar de `data`

**Problema:** `ApiResponse` tenía el campo `datas`, pero la API responde con `data`. No compilaba y, aunque compilara, las listas iban a llegar vacías.

**Solución:** Cambié el nombre a `data` y con Ctrl + R reemplacé todos los `.datas` por `.data`.

Error:

![Error](docs/img/02-data-error.png)

ApiResponse corregido:

![ApiResponse corregido](docs/img/02-data-apiresponse.png)

Reemplazo:

![Reemplazo](docs/img/02-data-reemplazo.png)

### 3. Faltaba peopleRepository

**Problema:** `PeopleViewModel` usa `peopleRepository` y no estaba creado.

**Solución:** Lo agregué en `TaskManagerApp`.

```kotlin
val peopleRepository: IPeopleRepository by lazy {
    PeopleRepositoryImpl(RetrofitClient.peopleApiService)
}
```

Error:

![Error](docs/img/03-peoplerepo-error.png)

### 4. URL base incorrecta

**Problema:** El `BASE_URL` era el de un examen anterior y ese servidor está detenido (error 403).

**Solución:** Lo cambié por la URL del API del proyecto, sin el `/swagger/` del final.

URL vieja:

![URL vieja](docs/img/04-url-vieja.png)

Error 403:

![Error 403](docs/img/04-url-error403.png)

URL nueva:

![URL nueva](docs/img/04-url-nueva.png)

### 5. Rutas vacías en TaskApiService

**Problema:** Todas las anotaciones estaban vacías (`@GET("")`, `@POST("")`, etc.).

**Solución:** Les puse las rutas del Swagger: `api/tasks`, `api/tasks/{id}` y `api/tasks/metrics`.

Antes:

![Antes](docs/img/05-rutas-antes.png)

Después:

![Después](docs/img/05-rutas-despues.png)

### 6. Estado fijo COMPLETED al crear tarea

**Problema:** Toda tarea nueva se guardaba como `COMPLETED`, pero la API pide que empiece en `PENDING`.

**Solución:** Lo cambié a `TaskStatus.PENDING`.

Antes:

![Antes](docs/img/06-estado-antes.png)

Después:

![Después](docs/img/06-estado-despues.png)

### 7. La lista de tareas leía de Room

**Problema:** `taskRepository` usaba la base local (Room), por eso TaskList salía vacía y nunca llamaba a la API.

**Solución:** Ahora `taskRepository` usa `taskRemoteRepository`.

Antes:

![Antes](docs/img/07-room-antes.png)

Después:

![Después](docs/img/07-room-despues.png)

### 8. Valores fijos al guardar en TaskActivity

**Problema:** El título iba vacío y el estado, la prioridad y el asignado estaban escritos a mano en el código.

**Solución:** Ahora se leen de los campos de la pantalla.

Antes:

![Antes](docs/img/08-valores-antes.png)

Después:

![Después](docs/img/08-valores-despues.png)

### 9. Formato de fecha al guardar

**Problema:** La fecha se leía con `yyyy/MM/DD`, fallaba y siempre se guardaba la fecha de hoy.

**Solución:** Cambié el formato a `dd/MM/yyyy`.

Antes:

![Antes](docs/img/09-fecha-antes.png)

Después:

![Después](docs/img/09-fecha-despues.png)

### 10. El dropdown Assign to leía people.json

**Problema:** El spinner se llenaba con un archivo local y no con la API.

**Solución:** Quité esa carga. Ahora el spinner se llena en `observePeople()` y agregué la variable `currentAssignee` para que al abrir una tarea quede seleccionado el asignado.

```kotlin
private var currentAssignee: String? = null
```

Esto se quitó:

![Esto se quitó](docs/img/10-assign-quitar.png)

En observePeople():

![En observePeople()](docs/img/10-assign-observe.png)

En searchTask():

![En searchTask()](docs/img/10-assign-search.png)

En cleanScreen():

![En cleanScreen()](docs/img/10-assign-clear.png)

### 11. Respaldo con people.json en PeopleViewModel

**Problema:** Si la API fallaba se cargaba `people.json` y no se veía el error.

**Solución:** Quité `loadFallbackPeople()` y agregué un `Log.e` para ver el error en el Logcat.

Antes:

![Antes](docs/img/11-people-antes.png)

Después:

![Después](docs/img/11-people-despues.png)

### 12. Fecha del último cambio de estado

**Problema:** El formato `yyyy/dd/MM` mostraba el día y el mes al revés.

**Solución:** Lo cambié a `yyyy/MM/dd HH:mm:ss`.

Antes:

![Antes](docs/img/12-ultimo-cambio-antes.png)

Después:

![Después](docs/img/12-ultimo-cambio-despues.png)

### 13. Logging para producción

**Problema:** El nivel `BODY` imprime todos los datos de cada request en el Logcat.

**Solución:** Lo cambié a `BASIC`, que solo muestra el método, la URL y el código de respuesta.

Antes:

![Antes](docs/img/13-log-antes.png)

Después:

![Después](docs/img/13-log-despues.png)

## Pruebas

### Productos

La lista y el detalle de productos cargan desde el API (`GET api/products`).

<table><tr>
<td align="center"><img src="docs/img/prueba-productos-lista.png" width="220"><br>Lista</td>
<td align="center"><img src="docs/img/prueba-productos-detalle.png" width="220"><br>Detalle</td>
</tr></table>

### TaskList

El dashboard muestra los totales por estado y la lista trae las tareas del API. Una tarea cancelada se abre bloqueada y no se puede modificar.

<table><tr>
<td align="center"><img src="docs/img/prueba-tasklist-dashboard.png" width="220"><br>Dashboard y lista</td>
<td align="center"><img src="docs/img/prueba-tarea-cancelada.png" width="220"><br>Tarea cancelada</td>
</tr></table>

### Crear tarea

La tarea se guarda en `PENDING` y el asignado sale del dropdown que viene del API.

<table><tr>
<td align="center"><img src="docs/img/prueba-crear-guardado.png" width="220"><br>Tarea guardada (ID 122)</td>
<td align="center"><img src="docs/img/prueba-crear-lista.png" width="220"><br>En la lista</td>
</tr></table>

### Editar de PENDING a IN_PROGRESS

<table><tr>
<td align="center"><img src="docs/img/prueba-editar-pending.png" width="220"><br>Antes (PENDING)</td>
<td align="center"><img src="docs/img/prueba-editar-inprogress.png" width="220"><br>Después (IN_PROGRESS)</td>
</tr></table>

### Eliminar tarea

![Tarea eliminada](docs/img/prueba-eliminar.png)

## Mejoras

- El dropdown **Assign to** se llena solo desde la API, ya no usa `people.json`.
- Si falla la carga de personas, el error se ve en el Logcat.
- El logging quedó en `BASIC` para no mostrar datos en producción.
- Corregí el formato de la fecha del último cambio de estado.
