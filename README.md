# Proyecto 2 – TaskManager

**Estudiante:** Wagner Molina  
**Rama:** `proy2-Wagner`

## Implementación

Integré la API REST utilizando Retrofit y mantuve la estructura original del proyecto (Repository, ViewModel y StateFlow).

- **TaskActivity:** consulta, registro, modificación y eliminación de tareas mediante la API.
- **AssignTo y Products:** carga de datos desde sus respectivos endpoints.
- **Status y Priority:** se utilizaron los enums definidos según Swagger, debido a que no existen endpoints independientes para estos campos.
- **TaskList:** funcionamiento de las estadísticas y filtros por estado, con actualización de los datos al regresar a la pantalla.
- **Manejo de errores:** mensajes mediante Toast ante errores del servidor o problemas de conexión.

## API REST

Endpoints utilizados según la [documentación de Swagger](https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/swagger/).

| Método | Endpoint | Función |
|---|---|---|
| GET | `api/tasks` | Listar tareas |
| GET | `api/tasks/{id}` | Consultar tarea |
| POST | `api/tasks` | Crear tarea |
| PUT | `api/tasks/{id}` | Actualizar tarea |
| DELETE | `api/tasks/{id}` | Eliminar tarea |
| GET | `api/tasks/metrics` | Obtener estadísticas |
| GET | `api/people` | Listar personas |
| GET | `api/people/{id}` | Consultar persona |
| GET | `api/products` | Listar productos |
## Errores encontrados y soluciones

### 1. Errores de compilación

El proyecto no reconocía `PeopleApiService` ni `peopleRepository`. También había una diferencia entre el campo `datas` de `ApiResponse` y el campo `data` utilizado en los repositorios.

**Solución:** creé `PeopleApiService`, agregué el repositorio de personas en `TaskManagerApp` y corregí el nombre del campo en `ApiResponse`.

![Error de compilación](imgEvidencia/imgError1.png)

![Servicio de personas](imgEvidencia/Solucion1.png)

![Corrección de compilación](imgEvidencia/Solucion1b.png)

![Cambios en el código](imgEvidencia/Solucion1c.png)

### 2. Lista de tareas vacía

Con un breakpoint en `fetchMetrics()` comprobé que la aplicación utilizaba `TaskRoomRepository` en lugar del repositorio remoto.

**Solución:** cambié la referencia en `TaskManagerApp` a `taskRemoteRepository` para consultar las tareas desde el servidor.

![Repositorio local en el depurador](imgEvidencia/imgError2.png)

![Configuración del repositorio remoto](imgEvidencia/Solucion2.png)

### 3. AssignTo y Products sin conexión a la API

La URL anterior devolvía un error 403 (`Site Disabled`). También encontré rutas vacías en `TaskApiService` y que AssignTo se cargaba desde `people.json`.

**Solución:** configuré la URL de producción, completé las rutas según Swagger y eliminé la carga local de personas. Los dos dropdowns se alimentan desde la API.

![Error de conexión](imgEvidencia/imgError3.png)

![Configuración de la API](imgEvidencia/Solucion3.png)

![Carga de datos](imgEvidencia/Solucion3b.png)

### 4. Datos incorrectos al guardar

Al depurar `saveTask()` encontré valores fijos que no coincidían con los ingresados en el formulario. Esto provocaba un error 400 por el título vacío.

**Solución:** tomé los valores directamente del formulario y establecí `PENDING` como estado inicial de una tarea nueva.

![Datos enviados incorrectamente](imgEvidencia/imgError4.png)

![Lectura de datos del formulario](imgEvidencia/Solucion4.png)

### 5. Formato de fechas

La fecha seleccionada no se guardaba correctamente debido a un patrón incompatible, que provocaba una `DateTimeParseException`.

**Solución:** corregí los formatos a `dd/MM/yyyy` y `dd/MM/yyyy HH:mm:ss`, según correspondiera.

![Error al convertir la fecha](imgEvidencia/imgError5.png)

![Formato corregido](imgEvidencia/Solucion5.png)

![Corrección de fecha y hora](imgEvidencia/Solucion5b.png)

### 6. Persona asignada incorrecta al editar

Al cargar el adapter con los datos de la API, el dropdown regresaba a la primera posición y perdía la selección original de la tarea.

**Solución:** conservé la persona en `currentAssignedTo` y volví a seleccionar su valor mediante `updateAssignToSpinnerSelection()` después de cargar el adapter.

![Selección antes de cargar el adapter](imgEvidencia/imgError6.png)

![Selección modificada](imgEvidencia/imgError6b.png)

![Conservación de la persona asignada](imgEvidencia/Solucion6.png)

![Restauración de la selección](imgEvidencia/Solucion6b.png)

### 7. Estadísticas desactualizadas

Después de eliminar una tarea, la lista se actualizaba, pero el total seguía mostrando el valor anterior porque las métricas solo se consultaban al iniciar el ViewModel.

**Solución:** agregué `onResume()` con `loadTasks()` para volver a consultar la lista y las estadísticas al regresar a TaskList.

![Diferencia entre lista y métricas](imgEvidencia/imgError7.png)

![Recarga de datos](imgEvidencia/Solucion7.png)

### 8. Mensaje incorrecto cuando no hay internet

Al buscar una tarea sin conexión, `getById()` devolvía `null` ante una `UnknownHostException`, por lo que la aplicación indicaba que la tarea no existía.

**Solución:** agregué `executeRequest()` para distinguir los errores de conexión (`IOException`) de una respuesta 404 y mostrar el mensaje correspondiente.

![Error de conexión en el depurador](imgEvidencia/imgError8.png)

![Manejo de excepciones](imgEvidencia/Solucion8.png)

![Corrección del mensaje](imgEvidencia/Solucion8b.png)

## Pruebas realizadas

Realicé pruebas manuales para comprobar el registro, modificación y eliminación de tareas, además del funcionamiento de los filtros y las estadísticas.

| Prueba | Resultado obtenido |
|---|---|
| Registrar tarea | HTTP 201; estado inicial `PENDING` |
| Modificar tarea y cambiar estado | HTTP 200 |
| Eliminar tarea | HTTP 200; consulta posterior 404 |
| Estadísticas y filtro por estado | Coinciden con los datos de la API |
| Cerrar tarea con subtareas abiertas | HTTP 409: `TASK_HAS_OPEN_SUBTASKS` |
| Eliminar tarea con subtareas | HTTP 409: `TASK_HAS_SUBTASKS` |
| Guardar sin persona asignada | HTTP 400: `PERSON_REQUIRED` |
| Consultar y guardar sin conexión | Mensaje de conexión, sin cierre de la app |
| `assembleDebug` y `testDebugUnitTest` | `BUILD SUCCESSFUL` |

## Mejoras realizadas
- Mejora en los mensajes de error.
- Actualización de la lista de tareas padre después de guardar o eliminar.
## Detalles pendientes

- Desvinculación de productos y tareas padre al editar.
- Visualización de estadísticas sin conexión a internet.