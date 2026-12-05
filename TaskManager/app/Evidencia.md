# 📋 Evidencia de Solución de Problemas, Debugging y Mejoras

---

## 🛠️ 1. Corrección de Mapeo de Respuesta JSON (`ApiResponse`)
- **Problema Identificado:** La clase `ApiResponse.kt` declaraba la propiedad `datas: T?`, mientras que la especificación del API REST y la respuesta JSON devuelven la propiedad `data`. Esto causaba fallos de compilación e inconsistencias en la deserialización con Retrofit/Gson.
- **Solución:** Se actualizó `ApiResponse.kt` cambiando la propiedad a `val data: T?`. Se actualizaron las referencias en `TaskRemoteRepository.kt`, `ProductRepositoryImpl.kt` y `PeopleRepositoryImpl.kt`.
- **Evidencia**:
- **1** ![img.png](./img/img.png)
- **2**![img_1.png](./img/img_1.png)
- **4**![img_3.png](./img/img_3.png)
- **5**![img_4.png](./img/img_4.png)
- **6**![img_5.png](./img/img_5.png), ![img_6.png](./img/img_6.png)

---

## 🌐 2. Creación e Integración de `PeopleApiService`
- **Problema Identificado:** `RetrofitClient.kt` hacía referencia a `PeopleApiService`, la cual no existía en el paquete `data/remote`, provocando errores de compilación (`Unresolved reference 'PeopleApiService'`).
- **Solución:** Se creó el archivo `PeopleApiService.kt` definiendo las rutas `@GET("api/people")` y `@GET("api/people/{id}")`, y se añadió la importación correspondiente en `PeopleRepositoryImpl.kt`.
- **Evidencia**: ![img_7.png](./img/img_7.png)
---

## 🏗️ 3. Inyección de Repositorios en `TaskManagerApp`
- **Problema 1:** `PeopleViewModel` intentaba acceder a `(application as TaskManagerApp).peopleRepository`, pero dicha propiedad no estaba expuesta en `TaskManagerApp`.
  - **Solución:** Se agregó `val peopleRepository: IPeopleRepository` inicializada con `PeopleRepositoryImpl(RetrofitClient.peopleApiService)`.
- **Problema 2:** `taskRepository` apuntaba a la base de datos local de Room (`taskRoomRepository`) en lugar de `taskRemoteRepository`.
  - **Solución:** Se configuró `taskRepository` para utilizar `taskRemoteRepository`, permitiendo la interacción directa con la API REST.

---

## 🔌 4. Corrección de Rutas Endpoints en `TaskApiService`
- **Problema Identificado:** Las anotaciones `@GET("")`, `@POST("")`, `@PUT("")` y `@DELETE("")` en `TaskApiService.kt` contenían cadenas vacías `""`.
- **Solución:** Se definieron las rutas REST especificadas en la documentación Swagger:
  - `GET api/tasks` (con parámetro opcional `status`)
  - `GET api/tasks/{id}`
  - `POST api/tasks`
  - `PUT api/tasks/{id}`
  - `DELETE api/tasks/{id}`
  - `GET api/tasks/metrics`
- **Evidencia:** ![img_2.png](./img/img_2.png)
---

## 📝 5. Corrección de Valores Hardcodeados y Formato de Fecha en `TaskActivity`
- **Problema Identificado:**
  - En la función `saveTask()` de `TaskActivity.kt` se estaban asignando valores fijos:
    - `title = ""` (título vacío).
    - `selectedStatus = TaskStatus.COMPLETED` (estado forzado).
    - `selectedPriority = TaskPriority.CRITICAL` (prioridad forzada).
    - `selectedAssignee = "MArielos"` (asignado forzado).
  - El formato de fecha `parseStringToDateModern` usaba `"yyyy/MM/DD"`, el cual era incompatible con la fecha formateada en pantalla `"dd/MM/yyyy"`.
- **Solución:**
  - Se obtienen dinámicamente los valores ingresados y seleccionados por el usuario desde `txtTitle`, `spStatus`, `spPriority` y `spAssignTo`.
  - Se corrigió el patrón del formateador a `"dd/MM/yyyy"`.
- **Evidencia:** ![img_8.png](./img/img_8.png), ![img_9.png](./img/img_9.png)
---

## ⚙️ 6. Cumplimiento de Reglas del Negocio y API en `TaskViewModel`
- **Problema Identificado:** Al crear una nueva tarea en `TaskViewModel.kt`, el objeto insertado forzaba `status = TaskStatus.COMPLETED`.
- **Solución:** Se ajustó a `status = TaskStatus.PENDING`, cumpliendo con la regla #2 del backend REST API ("Las tareas creadas via POST /api/tasks deben inicializarse en PENDING").
- **Evidencia:** ![img_10.png](./img/img_10.png)
---

## 🔄 7. Carga Dinámica de Desplegables mediante REST API
- **Requerimiento:** Todos los dropdownlist (`status`, `priority`, `assignedTo` y `products`) en `TaskActivity` deben poblarse vía API y no desde archivos JSON locales.
- **Solución:**
  - `spAssignTo` (Personas): Se obtiene reactivamente a través de `PeopleViewModel` que consume `GET /api/people`.
  - `spRequiredProduct` (Productos): Se obtiene a través de `ProductViewModel` que consume `GET /api/products`.
  - `spStatus`: Se ajusta dinámicamente según la máquina de estados y las reglas del API.
  - `spPriority`: Se puebla a partir del Enum `TaskPriority`.

---

## 📊 8. Actualización de Métricas y Filtros en `TaskListActivity`
- **Mejora:** Se agregó la llamada a `taskViewModel.fetchMetrics()` en el ciclo de vida `onResume()` para garantizar que el panel superior de métricas y la lista filtrada por estado permanezcan sincronizados al volver a la pantalla.
- **Evidencia:** ![img_11.png](./img/img_11.png)

---

## 🚀 9. Refactorización de Buenas Prácticas y Traza de Errores (Debugging)
- **Problema Identificado:** 
  - Los repositorios (`TaskRemoteRepository`, `ProductRepositoryImpl` y `PeopleRepositoryImpl`) silenciaban las excepciones en los bloques `catch (e: Exception)` sin registrar ningún log. Esto impedía identificar fallos de red o parseo en Logcat.
  - Se detectó código muerto en `TaskViewModel.kt` (`_currentStatusFilter`).
- **Solución e Implementación:**
  - Se integró `Log.e(...)` con tags descriptivos en los tres repositorios para permitir la trazabilidad completa en la consola Logcat en caso de fallos de red.
  - Se removieron las variables innecesarias y código muerto.
