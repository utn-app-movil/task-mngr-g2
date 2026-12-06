# Errores y mejoras del Proyecto 2 - Abdiel Torres Gómez

## Error 1: Falta la interfaz PeopleApiService

Al intentar ejecutar la aplicación, esta no compilaba porque en `RetrofitClient.kt` se utilizaba una interfaz que no existía en el proyecto.

En la captura se observa que Android Studio marca `PeopleApiService` como una referencia no encontrada.

![](imgs/01-people-api-service-error.png)

**Solución:** Se creó la interfaz `PeopleApiService` dentro de `data/remote` para consultar las personas mediante la API.

![](imgs/01-people-api-service-solucion.png)

## Error 2: Falta de importación de PeopleApiService

Al volver a compilar la aplicación, se encontró otro error en `PeopleRepositoryImpl.kt`, debido a que se utilizaba la interfaz `PeopleApiService` sin haberla importado.

En la captura se observa que Android Studio no reconoce la interfaz.

![](imgs/02-importacion-error.png)

**Solución:** Se agregó la importación correspondiente para que el repositorio pueda utilizar la interfaz:

![](imgs/02-importacion-solucion.png)

## Error 3: Nombre incorrecto de la propiedad data

Al compilar la aplicación, se encontró un error porque en `ApiResponse.kt` la propiedad estaba definida como `datas`, mientras que en el repositorio se utilizaba `data`.

En la captura se observa que Android Studio no reconoce la propiedad `data`.

![](imgs/03-propiedad-datas.png)

![](imgs/03-referencia-data-error.png)

**Solución:** Se cambió el nombre de la propiedad de `datas` a `data`, respetando la estructura de respuesta de la API:

![](imgs/03-propiedad-data-solucion.png)

También se actualizó el acceso a `data` en el repositorio de tareas.

![](imgs/03-repositorio-data-solucion.png)

## Error 4: Repositorio de personas sin inicializar

Al compilar la aplicación, se encontró que `PeopleViewModel.kt` utilizaba el repositorio de personas, pero este no estaba declarado en `TaskManagerApp.kt`.

En la captura se observa que Android Studio no reconoce `peopleRepository`.

![](imgs/04-people-repository-error.png)

**Solución:** Se agregó el repositorio de personas en `TaskManagerApp.kt`, siguiendo la misma estructura del repositorio de productos:

![](imgs/04-people-repository-solucion.png)

## Error 5: Rutas incompletas en Retrofit

En `TaskApiService.kt`, las anotaciones de Retrofit tenían las rutas vacías, lo que impedía realizar correctamente las peticiones a los endpoints de tareas. Para comprobar el problema, se reprodujeron los errores de manera controlada mediante operaciones de consulta y guardado.

Rutas vacías en el código base original.

![](imgs/05-rutas-codigo-base.webp)

En el debugger se observa la llamada a `getTaskById()` desde `TaskRemoteRepository.kt` al consultar la tarea con ID 97.

![](imgs/05-rutas-debugger.webp)

Al continuar la ejecución, Retrofit indica que `@Path` no puede utilizarse sin una ruta relativa.

![](imgs/05-rutas-error-get.webp)

Otro ejemplo del mismo problema al guardar una tarea: falta la ruta de la anotación `@POST`.

![](imgs/05-rutas-error-post.webp)

**Solución:** Se definieron las rutas correspondientes a cada operación, siguiendo la documentación de la API REST.

![](imgs/05-rutas-solucion.webp)

## Error 6: URL incorrecta de la API

Al ingresar a la lista de tareas, la aplicación mostraba un error 403 y no cargaba la información. En el debugger se observa que el servidor devuelve el mensaje `Site Disabled` debido a que se utilizaba una URL que ya no estaba habilitada.

![](imgs/06-error-403.png)

Respuesta HTTP 403 con el mensaje `Site Disabled` en el debugger.

![](imgs/06-debugger-url.webp)

**Solución:** Se reemplazó la URL de `RetrofitClient.kt` por la proporcionada en el enunciado del proyecto:

![](imgs/06-url-solucion.png)

## Error 7: Título de tarea vacío

Al intentar guardar una tarea, la API indicaba que el título era obligatorio, aunque el campo estaba completado. En el debugger se observa que el campo contiene el valor "A", pero la variable `title` está vacía.

![](imgs/07-titulo-debugger.png)

**Solución:** Se modificó la asignación de la variable `title` para recuperar el texto ingresado en el formulario:

![](imgs/07-titulo-solucion.png)

## Error 8: Persona asignada hardcodeada

Al intentar guardar una tarea seleccionando a Diego Morales, la API indicaba que la persona seleccionada no existía. En el debugger se observa que la variable `selectedAssignee` contiene el valor "`MArielos`", independientemente de la persona seleccionada.

![](imgs/08-asignado-debugger.png)

**Solución:** Se modificó la variable para obtener la persona seleccionada en el formulario:

![](imgs/08-asignado-solucion.png)

El formulario muestra a Diego Morales como la persona seleccionada.

![](imgs/08-asignado-formulario.png)

## Error 9: Prioridad hardcodeada

Al guardar una tarea con prioridad `LOW`, esta se registraba como `CRITICAL`. En el debugger se observa que la variable `selectedPriority` contiene un valor fijo.

![](imgs/09-prioridad-debugger.png)

**Solución:** Se modificó la variable para obtener la prioridad seleccionada en el formulario:

![](imgs/09-prioridad-solucion.png)

## Error 10: Estado hardcodeado

Al intentar cambiar el estado de una tarea de `PENDING` a `IN_PROGRESS`, la API rechazaba la actualización. En el debugger se observa que la variable `selectedStatus` contiene el valor `COMPLETED`, aunque se seleccionó otro estado.

La API rechaza el cambio de estado aunque se seleccionó `IN_PROGRESS`.

![](imgs/10-estado-error-app.png)

![](imgs/10-estado-debugger.png)

**Solución:** Se modificó la variable para obtener el estado seleccionado en el formulario:

![](imgs/10-estado-solucion.png)

## Error 11: Fecha de vencimiento incorrecta

Al guardar una tarea con fecha de vencimiento 15/12/2026, se registraba con la fecha actual. En el debugger se observa que la conversión devuelve `null` debido al formato incorrecto, provocando que se utilice `LocalDate.now()`.

![](imgs/11-fecha-debugger.png)

**Solución:** Se corrigió el formato utilizado para convertir la fecha de vencimiento:

![](imgs/11-fecha-solucion.png)

## Error 12 (Mejora): Filtrado incorrecto de tareas padre

Al consultar la tarea con ID 97, esta aparecía entre las opciones de su propia tarea padre. En el debugger se observa que el filtro se ejecuta inicialmente con `currentEditingId = 0` y no se vuelve a ejecutar al consultar la tarea.

![](imgs/12-filtro-debugger.png)

La tarea con ID 97 aparece entre las opciones de tarea padre.

![](imgs/12-tarea-padre-antes.png)

**Solución:** Se modificó el filtrado de tareas padre para que se actualice al consultar una tarea existente, excluyendo la tarea que se está editando.

![](imgs/12-metodo-filtrado.png)

Llamada al método para actualizar las opciones de tarea padre.

![](imgs/12-llamada-filtrado.png)

Tarea con el id 97 queda excluida:

![](imgs/12-tarea-padre-despues.png)

## Error 13 (Mejora): Manejo incorrecto de errores al consultar productos

Al consultar un producto existente sin conexión a Internet, la aplicación indicaba que la información no existía. En el debugger se observa que se produce una excepción de conexión, pero el método `getOrNull()` devuelve `null`, descartando el error original.

El debugger muestra `UnknownHostException`.

![](imgs/13-producto-debugger.png)

La aplicación indica que la información no existe, aunque el producto con ID 1 sí existe.

![](imgs/13-producto-sin-conexion.png)

**Solución:** Se modificó el manejo de las excepciones para distinguir entre un producto inexistente y un problema de conexión, evitando que `getOrNull()` descarte el error original.

![](imgs/13-viewmodel-solucion.png)

El repositorio diferencia una respuesta 404 de una excepción de conexión.

![](imgs/13-repositorio-solucion.png)

## Error 14 (Mejora): Mensajes técnicos ante errores de conexión

Al consultar la lista de tareas sin conexión a Internet, la aplicación mostraba directamente el mensaje técnico de la excepción (`Unable to resolve host`), incluyendo la dirección del servidor, en lugar de proporcionar un mensaje comprensible para el usuario.

![](imgs/14-mensaje-tecnico.png)

**Solución:** Se creó el método `getErrorMessage()` para mostrar un mensaje más claro cuando ocurre un error de conexión.

![](imgs/14-metodo-mensaje.png)

Llamada al método en el manejo de excepciones del ViewModel.

![](imgs/14-llamada-metodo.png)

## Error 15 (Mejora): Estado inicial incorrecto al crear una tarea

En el método `saveTask()` de `TaskViewModel.kt`, se asignaba el estado `COMPLETED` a las nuevas tareas, aunque estas deben crearse con el estado `PENDING` según las reglas de la API.

![](imgs/15-estado-inicial-antes.png)

**Solución:** Se cambió el estado inicial a `PENDING` para mantener la coherencia con las reglas de la API.

![](imgs/15-estado-inicial-despues.png)

## Consideraciones sobre el código base

Durante el desarrollo del proyecto se realizaron algunas modificaciones necesarias para la integración de la API REST:

- Sustitución de la persistencia local mediante Room por el repositorio remoto.
- Eliminación de los archivos JSON con datos simulados y sustitución de estos por consultas a la API.

Estas modificaciones no se clasificaron como errores de programación ni como malas prácticas, debido a que, desde el inicio del proyecto, se conocía que el código base requería completar la integración con la API REST y dejar de utilizar la persistencia local y los datos simulados.

Por esta razón, se consideraron parte del proceso de implementación solicitado, diferenciándolas de los errores identificados durante las pruebas funcionales, la revisión del código y el proceso de debugging.
