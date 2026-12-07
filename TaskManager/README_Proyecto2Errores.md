# Proyecto 2 – TaskManager

## Descripción

Se integró la aplicación Android TaskManager con la API REST para consultar, registrar, actualizar y eliminar tareas, consultar personas y productos y visualizar estadísticas. Se mantuvo la estructura del proyecto y las tecnologías utilizadas en clase: Kotlin, Retrofit, Gson, corrutinas, StateFlow y Repository. Los estados y prioridades se mantienen como enumeraciones locales.

## Errores encontrados y soluciones

### 1. PeopleApiService inexistente

**Problema:** RetrofitClient.kt hacía referencia a PeopleApiService, pero la interfaz no existía, lo que impedía compilar.

**Antes:**

![Antes](evidencias/error-01-antes.png)

**Solución:** Se creó PeopleApiService.kt con las consultas GET api/people y GET api/people/{id}.

**Después:**

![Después](evidencias/error-01-despues.png)

### 2. URL base incorrecta

**Problema:** RetrofitClient.kt apuntaba a otra API.

**Antes:**

![Antes](evidencias/error-02-antes.png)

**Solución:** Se cambió BASE_URL a https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/ y se comprobó la comunicación. La dirección difiere de la indicada en el README original.

**Después:**

![Después](evidencias/error-02-despues.png)

### 3. Import faltante

**Problema:** PeopleRepositoryImpl.kt no reconocía PeopleApiService.

**Antes:**

![Antes](evidencias/error-03-antes.png)

**Solución:** Se agregó el import cr.ac.utn.taskmanager.data.remote.PeopleApiService.

**Después:**

![Después](evidencias/error-03-despues.png)

### 4. Repositorio de personas no declarado

**Problema:** PeopleViewModel no encontraba peopleRepository en TaskManagerApp.kt.

**Antes:**

![Antes](evidencias/error-04-antes.png)

**Solución:** Se declaró peopleRepository utilizando PeopleRepositoryImpl y RetrofitClient.peopleApiService.

**Después:**

![Después](evidencias/error-04-despues.png)

### 5. Rutas REST vacías

**Problema:** TaskApiService.kt tenía funciones con rutas vacías.

**Antes:**

![Antes](evidencias/error-05-antes.png)

**Solución:** Se completaron GET api/tasks, GET api/tasks/{id}, POST api/tasks, PUT api/tasks/{id}, DELETE api/tasks/{id} y GET api/tasks/metrics.

**Después:**

![Después](evidencias/error-05-despues.png)

### 6. Uso del repositorio local

**Problema:** TaskManagerApp.kt utilizaba taskRoomRepository para gestionar las tareas.

**Antes:**

![Antes](evidencias/error-06-antes.png)

**Solución:** Se cambió taskRepository para utilizar taskRemoteRepository, conservando el repositorio local existente.

**Después:**

![Después](evidencias/error-06-despues.png)

### 7. Nombre incorrecto en ApiResponse

**Problema:** La propiedad datas no coincidía con data en el JSON del servidor. La lista y las métricas no mostraban correctamente los datos.

**Antes:**

![Antes](evidencias/error-07-antes.png)

**Solución:** Se renombró la propiedad a data y se ajustaron las referencias de los repositorios.

**Después:**

![Después](evidencias/error-07-despues.png)

### 8. Formato incorrecto de fecha

**Problema:** TaskActivity.kt utilizaba yyyy/MM/DD para interpretar la fecha del formulario.

**Antes:**

![Antes](evidencias/error-08-antes.png)

**Solución:** Se cambió a dd/MM/yyyy. Los adaptadores Gson existentes convierten las fechas al formato ISO para la API.

**Después:**

![Después](evidencias/error-08-despues.png)



### 10. Identificador al registrar tareas

Como mejora preventiva se corrigió el manejo del identificador devuelto por el servidor para evitar utilizar un ID fijo cuando no se recibe el identificador esperado. Se comprobó nuevamente el registro de una tarea.

### 11. Procesamiento del error HTTP 404

**Problema:** getById() devolvía null cuando el servidor respondía con un error. La aplicación mostraba un mensaje genérico: The information was not found.

**Evidencia en Logcat:**

```text
GET /api/tasks/9999999
404 Not Found (146ms)
```

```json
{"data":null,"responseCode":"TASK_NOT_FOUND","message":"La tarea con el ID especificado no fue encontrada."}
```

**Solución:** Se reutilizó parseErrorResponse() en getById() y se lanzó una excepción con el mensaje del servidor. Se comprobó que la interfaz muestra el mensaje real mediante Toast.


