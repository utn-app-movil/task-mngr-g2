# PROYECTO - PARTE #2 CONSUMO DE APIS
##### ANA RUTH SALAS BELTRÁN


### REPORTE DE ERRORES Y LA SOLUCIÓN APLICADA (EVIDENCIA)
---
### 1. Error de `PeopleApiService` no encontrada
En el Archivo `RetrofitClient.kt` y en `PeopleRepository`, se intentaba utilizar el servicio de personas asignadas, pero el archivo `PeopleApiService.kt` no existía.
- **Solución:** Se creó el archivo `PeopleApiService.kt` con las anotaciones `@GET` correspondientes (`api/people`).

**Evidencia del error:**

![Error1_1](Evidencia/Error1_1.png)

![Error1_2](Evidencia/Error1_2.png)

**Evidencia de la solución:**

![Solucion1](Evidencia/Solucion1.png)


--- 

### 2. Error de nombre en la respuesta JSON (`data` vs `datas`)
En los archivos `ApiResponse.kt` y `ProductRepositoryImpl.kt`, el código intentaba leer  `response.body()?.data`, pero la clase `ApiResponse.kt` tenía definido el campo como `datas`.
- **Solución:** Se actualizó `ApiResponse.kt` con `@SerializedName("data") val data: T?` y se unificó la lectura con `.data`.

**Evidencia del error:**

![Error2_1](Evidencia/Error2_1.png)

![Error2_2](Evidencia/Error2_2.png)

![Error2_3](Evidencia/Error2_3.png)

![Error2_4](Evidencia/Error2_4.png)

**Evidencia de la solución:**

![Solucion2_1](Evidencia/Solucion2_1.png)

![Solucion2_2](Evidencia/Solucion2_2.png)


---

### 3. Clase no declarada (`peopleRepository` en `TaskManagerApp`)
En el archivo `TaskManagerApp.kt` no se inicializa `peopleRepository` que se utiliza en `PeopleViewModel.kt` pero esta propiedad nunca fue declarada en la clase de aplicación `Application`
- **Solución:** Se declaró e inicializó `peopleRepository` en `TaskManagerApp.kt` usando `PeopleRepositoryImpl(RetrofitClient.peopleApiService)`.

**Evidencia del error:**

![Error3](Evidencia/Error3.png)

**Evidencia de la solución:**

![Solucion3](Evidencia/Solucion3.png)


---

### 4. URL Base incorrecta ("Site Disabled")
En el archivo `RetrofitClient.kt`, la aplicación mostraba "Site Disabled" y no cargaba datos porque `BASE_URL` apuntaba a una dirección no apropiada.
- **Solución:** Se reemplazó `BASE_URL` por la dirección proporcionada por el profesor: `https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/`.

**Evidencia del error:**

![Error_4](Evidencia/Error_4.png)

**Evidencia de la solución:**

![Solucion4_1](Evidencia/Solucion4_1.png)

![Solucion4_2](Evidencia/Solucion4_2.png)


---

### 5. Endpoints Vacíos en `TaskApiService`
En el archivo `TaskApiService.kt`, las anotaciones de “POST”, “GET”, “PUT” están vacías.
- **Solución:** Se completaron con las rutas oficiales de Swagger de Azure (`api/tasks`, `api/tasks/{id}`, `api/tasks/metrics`, etc...).

**Evidencia del error:**

![Error5](Evidencia/Error5.png)

**Evidencia de la solución:**

![Solucion5](Evidencia/Solucion5.png)


---

### 6. Requerimiento: Dropdowns desde el API en `TaskActivity`
En el archivo `TaskActivity.kt`, en ell campo `spAssignTo` cargaba los nombres desde un archivo JSON local (`people.json`), incumpliendo la regla de que los dropdowns deben venir del API.
Además, `PeopleViewModel` hacía fallback al JSON esto si el API fallaba, y al editar una tarea existía una condición que si las personas aún no terminaban de cargar del servidor, lo que podía reasignar la tarea por error.
- **Solución:** Se modificó `TaskActivity.kt` para que pueda estar de forma reactiva en el `PeopleViewModel` conectado al API remoto de personas.

**Evidencia del error:**

![Error6](Evidencia/Error6.png)

![Error6_1](Evidencia/Error6_1.png)

**Evidencia de la solución:**

![Solucion6](Evidencia/Solucion6.png)

![Solucion6_1](Evidencia/Solucion6_1.png)

Se implementó observación reactiva con `PeopleViewModel.people` y se añadió el control de `currentAssignedTo` para asegurar que el asignado correcto se seleccione automáticamente tan pronto como la respuesta del API llegue.

---

### 7. Validación de datos/título por el usuario
En el archivo `TaskActivity.kt`, `saveTask()` ignoraba lo que el usuario escribía/seleccionaba y guardaba valores fijos. Además, no validaba que el título estuviera lleno.
- **Solución:** Se actualizó el método `saveTask()` en `TaskActivity.kt` para que deje de utilizar los datos de prueba y ahora toma  los datos reales escritos por el usuario. Además, se aseguró que `isValidationData()` valida que obligatoriamente que el título no esté en blanco.

**Evidencia del error:**

![Error7](Evidencia/Error7.png)

![Error7_1](Evidencia/Error7_1.png)

**Evidencia de la solución:**

![Solucion7](Evidencia/Solucion7.png)

![Solucion7_1](Evidencia/Solucion7_1.png)


---

### 8. Formato de fecha incorrecto y ocultamiento de fallos
Se usaba `"yyyy/MM/DD"` y `?: LocalDate.now()` que ocultaba un error guardando la fecha de hoy. Además, el formato del último cambio de estado estaba al revés `yyyy/dd/MM`.
- **Solución:** Se corrigió el patrón de fecha de la fecha de vencimiento en `TaskActivity.kt`, reemplazando el formato erróneo `"yyyy/MM/DD"` por el formato correcto `"dd/MM/yyyy"`, evitando así que el sistema fallara y no guardara por defecto la fecha de hoy.

**Evidencia del error:**

![Error8](Evidencia/Error8.png)

![Error8_1](Evidencia/Error8_1.png)

**Evidencia de la solución:**

![Solucion8](Evidencia/Solucion8.png)

![Solucion8_1](Evidencia/Solucion8_1.png)
