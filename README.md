# task-mngr-g2

## Correcciones y cambios

### Bugs corregidos

**URL del API incorrecto**  
La URL base en `RetrofitClient` apuntaba a un servidor incorrecto.
Se corrige con la URL correcta del API.

![URL corregida](images/image1.png)

---

**Comillas simples fuera de lugar en `RetrofitClient`**  
El `PeopleApiService` se instanciaba con backticks incorrectos causando
un error de compilación. Se eliminan y se escribe correctamente.

![Comillas corregidas](images/image2.png)

---

**Campos hardcodeados en `TaskActivity`**  
Al construir la tarea, `selectedStatus` estaba fijo en `COMPLETED`,
`selectedPriority` en `CRITICAL` y `selectedAssignee` en `"MArielos"`.
Se corrigen para que lean dinámicamente desde los spinners.

![Campos corregidos](images/image3.png)

---

**Gson en `RetrofitClient` retornaba lista como null**  
Se agrega estrategia de nombrado en el `GsonBuilder` para que el campo
`datas` del envelope sea reconocido correctamente.

![Gson corregido](images/image4.png)

---

**`PeopleRepositoryImpl` usaba campo incorrecto**  
El repositorio leía `.data` pero el envelope usa `.datas`.
Se corrige en `getPeople()` y `getPersonById()`.

![PeopleRepository corregido](images/image5.png)

---

**`saveTask` guardaba tareas con estado `COMPLETED`**  
Al crear una tarea nueva el ViewModel asignaba `TaskStatus.COMPLETED`
como estado inicial. Se corrige a `TaskStatus.PENDING` según las reglas de negocio.

![saveTask corregido](images/image6.png)

---

**Rutas de endpoints faltantes en `TaskApiService`**  
Los métodos de Retrofit no tenían rutas en sus anotaciones.
Se agregan todas las rutas correctas para `@GET`, `@POST`, `@PUT` y `@DELETE`.

![Endpoints agregados](images/image7.png)

---

### Agregaciones

Se agregan las instancias de `peopleRepository` y `taskRepository` en
`TaskManagerApp`, conectándolos con `RetrofitClient`.

![Repositorios agregados](images/image8.png)

### evidencia

se muestra la captura de datos

![Evidencia1](images/Image9.png)

![Evidencia2](images/Image10.png)

![Evidencia3](images/Image11.png)

![Evidencia4](images/image12.png)