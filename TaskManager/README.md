# 🚀 TaskManager - Proyecto 2: Integración de API REST & Optimización de Producción

Repositorio de trabajo para el **Proyecto 2** del curso de Desarrollo de Aplicaciones Móviles Android.

- **Rama de Trabajo:** `proy2-ever` (Pull Request hacia `proy2`)
- **Título del PR sugerido:** `EverBarahona-Proyecto2`
- **Documentación de Swagger de la API REST:** [Azure Swagger UI](https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/swagger/)

---

## 🏛️ Arquitectura y Tecnologías Implementadas

1. **Cliente HTTP & Serialización:**
   - **Retrofit 2** y **OkHttp 3** con interceptor de logging (`HttpLoggingInterceptor`) y timeouts configurados (30s) para entornos de producción.
   - **Gson** con adaptadores personalizados (`LocalDateAdapter` y `LocalDateTimeAdapter`) para garantizar la serialización y deserialización correcta de fechas en formato ISO (`YYYY-MM-DD` y `YYYY-MM-DDTHH:mm:ss`).
2. **Patrón de Arquitectura:**
   - Arquitectura MVVM (Model-View-ViewModel) con Clean Repository Pattern (`ITaskRepository`, `IProductRepository`, `IPeopleRepository`).
   - Programación asíncrona mediante **Kotlin Coroutines** (`viewModelScope.launch`) y flujos reactivos (`StateFlow` con `repeatOnLifecycle`).
3. **Manejo de Errores Robustos:**
   - Parseo automático del cuerpo de error HTTP (`response.errorBody()`) para extraer mensajes detallados de la API (`ApiResponse`) ante códigos 400, 404, 409, etc.

---

## 🎯 Especificaciones y Funcionalidades Implementadas

### 1. Poblamiento Dinámico de Dropdowns en `TaskActivity`
- Todos los dropdowns (`spStatus`, `spPriority`, `spAssignTo`, y `spRequiredProduct`) se cargan de forma dinámica mediante las APIs REST correspondientes:
  - **Personas (`Assignto`):** Consumido desde el endpoint `/api/people` a través de `PeopleViewModel` y `PeopleRepositoryImpl`.
  - **Productos (`RequiredProduct`):** Consumido desde el endpoint `/api/products` a través de `ProductViewModel` y `ProductRepositoryImpl` (con validación de stock > 0).
  - **Estados y Prioridades:** Mapeo de enums del dominio (`TaskStatus`, `TaskPriority`) validados contra las reglas de transición del servidor.

### 2. Panel de Métricas y Filtrado en `TaskListActivity`
- **Estadísticas de Tareas (Dashboard):** Tarjeta superior en `activity_task_list.xml` que muestra en tiempo real las métricas obtenidas desde `/api/tasks/metrics` (Total, Pendientes, En Proceso, Completadas, Canceladas).
- **Filtro por Estado:** Spinner selector (`spFilterStatus`) que permite filtrar la lista de tareas dinámicamente (`TODAS`, `PENDING`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`) enviando el parámetro `?status=` al endpoint `/api/tasks`.

---

## 🔍 Evidencias de Debugging, Pruebas y Solución de Problemas

Durante el desarrollo e integración con la API compartida en producción (Azure), se realizaron las siguientes pruebas y validaciones:

1. **Formato de Fechas y Nulos en Gson:**
   - *Problema detectado:* La API lanzaba error 400 al enviar `LocalDate` debido al formato por defecto de Gson.
   - *Solución:* Implementación de `LocalDateAdapter` y `LocalDateTimeAdapter` registrados en el `GsonBuilder`. Verificado mediante pruebas unitarias en `TaskApiGsonUnitTest.kt`.
2. **Extracción de Mensajes de Error de Negocio (HTTP 409 / 400):**
   - *Problema detectado:* Las excepciones de validación de negocio (por ejemplo, intentar editar tareas completadas o cancelar sin razón de cancelación) venían en el cuerpo de error HTTP.
   - *Solución:* Se implementó `parseErrorResponse()` en los repositorios remotos para extraer el campo `message` del envoltorio `ApiResponse<T>`.
3. **Pruebas Unitarias Ejecutadas con Éxito:**
   - `TaskApiGsonUnitTest`: Pruebas de serialización de fechas, deserialización de `ApiResponse<Task>`, `ApiResponse<List<Person>>`, `ApiResponse<List<Product>>`, y métricas.

---

## ✨ Mejoras Añadidas en la Aplicación

- **Fallback Local de Métricas:** Si el endpoint de métricas falla temporalmente, el `TaskViewModel` calcula localmente las métricas a partir de la lista actual de tareas para evitar bloqueos en el dashboard.
- **Validación de Stock de Productos:** En `TaskActivity`, al seleccionar un producto requerido, se valida que tenga stock disponible (`cantidad > 0`) antes de permitir guardar la tarea.
- **Optimización de Producción:** Configuración de timeouts de red (30 segundos) y interceptores seguros en `RetrofitClient`.
