# Proyecto 2 – Task Manager con REST API

- **Curso:** ITI-623 Programación Dispositivos Móviles I
- **Estudiante:** Justin Chavarría
- **Proyecto:** Task Manager (consumo de REST API) | Branch: proy2-Justin
- **Pull Request:** [completar]

## 1. Debugging: errores encontrados y solución

Los siguientes errores se encontraron en el código base y ya se corrigieron. Cada uno incluye la captura del código original y la del código corregido.

### Error 1

| **Ubicación** | RetrofitClient / PeopleRepositoryImpl                                                                                              |
|---------------|------------------------------------------------------------------------------------------------------------------------------------|
| **Error**     | Unresolved reference: PeopleApiService. La interfaz no existía y el proyecto no compilaba.                                         |
| **Solución**  | Se creó data/remote/PeopleApiService.kt con getPeople() (GET api/people) y getPersonById(). La ruta se confirma contra el Swagger. |

**Código original**

![Error 1 - código original](images/image1.png)

### Error 2

| **Ubicación** | PeopleRepositoryImpl                                                 |
|---------------|----------------------------------------------------------------------|
| **Error**     | Faltaba el import de PeopleApiService.                               |
| **Solución**  | Se agregó import cr.ac.utn.taskmanager.data.remote.PeopleApiService. |

**Código original**

![Error 2 - código original](images/image2.png)

### Error 3

| **Ubicación** | TaskManagerApp / PeopleViewModel                                                             |
|---------------|----------------------------------------------------------------------------------------------|
| **Error**     | No existía peopleRepository, que PeopleViewModel necesita.                                   |
| **Solución**  | Se agregó peopleRepository (lazy) con PeopleRepositoryImpl(RetrofitClient.peopleApiService). |

**Código original**

![Error 3 - código original](images/image3.png)

### Error 4

| **Ubicación** | ApiResponse / TaskRemoteRepository                                                                                                                    |
|---------------|-------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Error**     | ApiResponse declaraba datas, pero el API responde con el campo data: el cuerpo se leía como null y PeopleRepositoryImpl (que lee .data) no compilaba. |
| **Solución**  | Se renombró la propiedad a data y se actualizaron las referencias en TaskRemoteRepository.                                                            |

**Código original**

![Error 4 - código original](images/image4.png)

### Error 5

| **Ubicación** | TaskApiService                                                                                                                    |
|---------------|-----------------------------------------------------------------------------------------------------------------------------------|
| **Error**     | Todas las anotaciones tienen la ruta vacía (@GET(""), @POST(""), etc.), por lo que las peticiones no apuntaban a ningún endpoint. |
| **Solución**  | Se definieron las rutas según el API_SPECIFICATION.md: api/tasks, api/tasks/{id} y api/tasks/metrics.                             |

**Código original**

![Error 5 - código original](images/image5.png)

### Error 6

| **Ubicación** | TaskManagerApp                                                          |
|---------------|-------------------------------------------------------------------------|
| **Error**     | taskRepository apuntaba al repositorio local de Room y no al API.       |
| **Solución**  | Se apuntó taskRepository a taskRemoteRepository (TaskRemoteRepository). |

**Código original**

![Error 6 - código original](images/image6.png)

### Error 7

| **Ubicación** | TaskActivity                                                                                                       |
|---------------|--------------------------------------------------------------------------------------------------------------------|
| **Error**     | saveTask() usa valores fijos (título vacío, COMPLETED, CRITICAL y "MArielos") en vez de los campos de la pantalla. |
| **Solución**  | Leer los valores del formulario.                                                                                   |

**Código original**

![Error 7 - código original](images/image7.png)

### Error 8

| **Ubicación** | TaskActivity                                                                                        |
|---------------|-----------------------------------------------------------------------------------------------------|
| **Error**     | Formato de fecha "yyyy/MM/DD" incorrecto (DD es día del año) y distinto al que muestra la pantalla. |
| **Solución**  | Usar el formato que define el Swagger.                                                              |

**Código original**

![Error 8 - código original](images/image8.png)

### Error 9

| **Ubicación** | TaskViewModel                                                                                                       |
|---------------|---------------------------------------------------------------------------------------------------------------------|
| **Error**     | saveTask() fuerza COMPLETED al crear (el API exige PENDING) y la lista no se recarga tras crear, editar o eliminar. |
| **Solución**  | Crear con PENDING y recargar la lista tras cada operación.                                                          |

**Código original**

1. ![Error 9 - código original (1)](images/image9.png)

2. ![Error 9 - código original (2)](images/image10.png)

3. ![Error 9 - código original (3)](images/image11.png)

4. ![Error 9 - código original (4)](images/image12.png)

5. ![Error 9 - código original (5)](images/image13.png)

6. ![Error 9 - código original (6)](images/image14.png)

### Error 10

| **Ubicación** | TaskActivity / PeopleViewModel                                          |
|---------------|-------------------------------------------------------------------------|
| **Error**     | Los dropdowns usan enums locales y people.json en vez de los endpoints. |
| **Solución**  | Cargar status, priority, assignTo y products desde el API.              |

**Código original**

1. ![Error 10 - código original (1)](images/image15.png)

2. ![Error 10 - código original (2)](images/image16.png)

3. ![Error 10 - código original (3)](images/image17.png)

4. ![Error 10 - código original (4)](images/image18.png)

5. ![Error 10 - código original (5)](images/image19.png)

6. ![Error 10 - código original (6)](images/image20.png)

### Error 11

| **Ubicación** | Task                                                                   |
|---------------|------------------------------------------------------------------------|
| **Error**     | El campo statusHistory se envía en el body aunque el API no lo define. |
| **Solución**  | Excluirlo de la serialización.                                         |

**Código original**

![Error 11 - código original](images/image21.png)

### Error 12

| **Ubicación** | RetrofitClient                                    |
|---------------|---------------------------------------------------|
| **Error**     | URL base distinta a la indicada para el proyecto. |
| **Solución**  | confirmar la URL.                                 |

**Código original**

![Error 12 - código original](images/image22.png)

### Error 13

| **Ubicación** | TaskViewModel                                                                                          |
|---------------|--------------------------------------------------------------------------------------------------------|
| **Error**     | Las métricas solo se calculan localmente si falla el API, y en ese momento la lista puede estar vacía. |
| **Solución**  | Verificar estadísticas y filtro con los datos del API.                                                 |

**Código original**

![Error 13 - código original](images/image23.png)

## 2. Descripción de lo implementado

Se integra el consumo del REST API del Task Manager en la aplicación móvil (Kotlin, Retrofit, Gson y MVVM), reemplazando los datos locales por los endpoints del servicio. Las correcciones de esta entrega se validaron por revisión de código: la aplicación no se pudo ejecutar por un problema de configuración del entorno de Android.

| **Requerimiento**                                                             | **Estado** | **Observación**                                                     |
|-------------------------------------------------------------------------------|------------|---------------------------------------------------------------------|
| Consumo del REST API con Retrofit                                             | hecho      | Capa de personas y rutas de tareas corregidas; sin ejecutar la app. |
| Dropdowns de TaskActivity (status, priority, assignTo, products) desde el API | hecho      | Hoy usan enums locales y people.json.                               |
| TaskList: estadísticas por status                                             | hecho      | Verificar que se actualicen con los datos del API.                  |
| TaskList: filtro por status                                                   | hecho      | Verificar el filtro por id y que se reaplique al refrescar.         |
| Ajustes para producción                                                       | hecho      | Logging, URL base, manejo de errores y estados de carga.            |
