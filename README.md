# task-mngr-g2

Proyecto 2 - TaskManager (app Android en Kotlin conectada a una REST API).

## Errores encontrados en el proyecto

Este documento también está disponible en Word: [Errores_encontrados_en_el_proyecto.docx](docs/Errores_encontrados_en_el_proyecto.docx)

### 1. La base URL de la API no es la correcta y nos redirige a una página caída

[Problema1](imagenes/Problema1)
[Problema1.1](imagenes/Problema1.1.png)

### 2. En `RetrofitClient` se llamaba a una `PeopleApiService` que no estaba implementada en el proyecto

![Problema2](imagenes/Problema2.png)

### 3. En `TaskApiService` las funciones se declaraban como `GET("")`, por lo que nunca iban a llamar al API a la hora de probarlo

![Problema3](imagenes/Problema3.png)

### 4. En `PeopleRepositoryImpl` no se importaba `PeopleApiService`

![Problema4](imagenes/Problema4.png)

### 5. En `TaskRemoteRepository` se llamaba a `emptyList` por lo que se pasaba por alto cualquier error al conseguir las tareas

![Problema5](imagenes/Problema5.png)

### 6. En `ProductRepositoryImpl` se usaba `response.message`, lo que devuelve un mensaje de error genérico

![Problema6](imagenes/Problema6.png)

### 7. En `TaskViewModel` la tarea recién ingresada se guardaba como COMPLETED

![Problema7](imagenes/Problema7.png)

### 8. En `TaskActivity` al guardar una nueva tarea se guardaba con título vacío, estado completado, prioridad crítica y un valor fijo hacia "MArielos"

![Problema8](imagenes/Problema8.png)

### 9. La fecha estaba mal puesta y, si llegaba a fallar, usaba la fecha de ese día sin avisar

![Problema9](imagenes/Problema9.png)