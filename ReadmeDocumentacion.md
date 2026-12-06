# TaskManager - Proyecto 2

## Introducción

El proyecto consiste en adaptar la aplicación TaskManager para trabajar con una API REST. Durante el desarrollo se revisó el código proporcionado, se identificaron errores de configuración y funcionamiento, y se realizaron las correcciones necesarias para gestionar las tareas mediante el servicio remoto.

En esta documentación se presentan los problemas encontrados, las soluciones aplicadas, las mejoras realizadas y las pruebas de funcionamiento de la aplicación.

---

## 1. Configuración de la API REST

### 1.1. Configuración de la URL base

| Problema identificado | Solución aplicada |
|---|---|
| La URL base no correspondía al servidor proporcionado. | Se actualizó BASE_URL en RetrofitClient.kt. |

**Evidencia:**

![Configuración de BASE_URL](img/Captura%20de%20pantalla%202026-12-05%20135831.png)

### 1.2. Corrección de ApiResponse

| Problema identificado | Solución aplicada |
|---|---|
| El atributo datas no coincidía con la estructura de respuesta de la API. | Se cambió datas por data en ApiResponse.kt. |
| Existían referencias al atributo incorrecto. | Se actualizaron las referencias correspondientes en TaskRemoteRepository.kt. |

**Evidencia del problema:**

![ApiResponse original](img/Captura%20de%20pantalla%202026-12-05%20134915.png)

### 1.3. Implementación del servicio de personas

| Problema identificado | Solución aplicada |
|---|---|
| No existía una interfaz para consultar las personas desde la API. | Se creó PeopleApiService.kt. |
| Faltaba importar la interfaz del servicio. | Se agregó la importación en PeopleRepositoryImpl.kt. |
| El repositorio de personas no estaba declarado. | Se configuró en TaskManagerApp.kt. |

**Creación de PeopleApiService:**

![PeopleApiService](img/Captura%20de%20pantalla%202026-12-05%20140048.png)

**Configuración del repositorio de personas:**

![PeopleRepository](img/Captura%20de%20pantalla%202026-12-05%20140136.png)

---

## 2. Configuración de los endpoints

### 2.1. Rutas de TaskApiService

Las anotaciones de Retrofit no tenían configuradas las rutas correspondientes a las operaciones de tareas.

Se completaron las rutas utilizando la especificación de la API.

| Método | Endpoint | Funcionalidad |
|---|---|---|
| GET | /api/tasks | Obtener las tareas. |
| GET | /api/tasks/{id} | Consultar una tarea por ID. |
| POST | /api/tasks | Registrar una tarea. |
| PUT | /api/tasks/{id} | Actualizar una tarea. |
| DELETE | /api/tasks/{id} | Eliminar una tarea. |
| GET | /api/tasks/metrics | Obtener las estadísticas. |

**Evidencias de las rutas sin configurar:**

**GET:**

![GET Tasks](img/Captura%20de%20pantalla%202026-12-05%20140416.png)

**GET por ID:**

![GET Task by ID](img/Captura%20de%20pantalla%202026-12-05%20140457.png)

**POST:**

![POST Task](img/Captura%20de%20pantalla%202026-12-05%20140525.png)

**PUT:**

![PUT Task](img/Captura%20de%20pantalla%202026-12-05%20140619.png)

**DELETE:**

![DELETE Task](img/Captura%20de%20pantalla%202026-12-05%20140648.png)

**GET Metrics:**

![GET Metrics](img/Captura%20de%20pantalla%202026-12-05%20140657.png)

### 2.2. Activación del repositorio remoto

| Problema identificado | Solución aplicada |
|---|---|
| La aplicación utilizaba Room como repositorio de tareas. | Se activó taskRemoteRepository en TaskManagerApp.kt para realizar las operaciones mediante la API REST. |

**Evidencia del repositorio utilizado originalmente:**

![Repositorio Room](img/Captura%20de%20pantalla%202026-12-05%20141051.png)

---

## 3. Carga de personas desde la API

### 3.1. Eliminación de la dependencia del archivo JSON

| Problema identificado | Solución aplicada |
|---|---|
| Las personas podían cargarse desde un archivo JSON local. | Se utilizó GET /api/people como origen de los datos. |
| Existía una carga alternativa desde JSON cuando fallaba la consulta. | Se eliminó loadFallbackPeople(). |
| El Spinner podía inicializarse con información local. | Se modificó la carga para utilizar los datos obtenidos desde la API. |

**Método de carga de personas:**

![Carga de personas](img/Captura%20de%20pantalla%202026-12-05%20142038.png)

**Método de carga alternativa:**

![Fallback JSON](img/Captura%20de%20pantalla%202026-12-05%20142111.png)

**Carga de personas desde assets:**

![Carga desde assets](img/Captura%20de%20pantalla%202026-12-05%20142310.png)

**Observador de personas:**

![Observe People](img/Captura%20de%20pantalla%202026-12-05%20142418.png)

### 3.2. Selección de la persona asignada

| Problema identificado | Solución aplicada |
|---|---|
| La persona asignada tenía un valor fijo dentro del código. | Se obtuvo la persona directamente desde el Spinner. |
| Existía la posibilidad de registrar una tarea sin una persona seleccionada. | Se agregó una validación dentro de isValidationData(). |

**Persona asignada mediante un valor fijo:**

![Persona hardcodeada](img/Captura%20de%20pantalla%202026-12-05%20142604.png)

**Validación de la selección:**

![Validación de persona](img/Captura%20de%20pantalla%202026-12-05%20142713.png)

### 3.3. Conservación de la persona asignada

| Problema identificado | Solución aplicada |
|---|---|
| Los datos de la tarea y las personas podían cargarse en diferente orden. | Se agregó currentAssignee para recuperar la persona asignada después de cargar el Spinner. |

**Evidencia:**

![Current Assignee](img/Captura%20de%20pantalla%202026-12-05%20142814.png)

---

## 4. Correcciones en el registro de tareas

### 4.1. Estado de la tarea

| Problema identificado | Solución aplicada |
|---|---|
| El estado de la tarea estaba definido directamente como COMPLETED. | Se obtuvo el estado seleccionado desde el Spinner en saveTask(). |

**Evidencia del problema:**

![Estado hardcodeado](img/Captura%20de%20pantalla%202026-12-05%20143752.png)

### 4.2. Prioridad de la tarea

| Problema identificado | Solución aplicada |
|---|---|
| La prioridad estaba definida directamente como CRITICAL. | Se obtuvo la prioridad seleccionada por el usuario desde el Spinner. |

**Evidencia del problema:**

![Prioridad hardcodeada](img/Captura%20de%20pantalla%202026-12-05%20143918.png)

### 4.3. Estado inicial de las tareas

| Problema identificado | Solución aplicada |
|---|---|
| Las nuevas tareas se preparaban con estado COMPLETED. | Se cambió el estado inicial a PENDING dentro de saveTask() de TaskViewModel.kt. |

**Evidencia del problema:**

![Estado inicial incorrecto](img/Captura%20de%20pantalla%202026-12-05%20144303.png)

### 4.4. Bloqueo del estado durante el registro

| Problema identificado | Solución aplicada |
|---|---|
| El usuario podía modificar el estado al registrar una nueva tarea. | Se agregó la condición !isEditMode dentro de updateStatusSpinner(). |

**Evidencia:**

![Bloqueo del Spinner](img/Captura%20de%20pantalla%202026-12-05%20144513.png)

### 4.5. Corrección del título

| Problema identificado | Solución aplicada |
|---|---|
| El título se enviaba vacío a la API, aunque el usuario ingresara información. | Se obtuvo el título directamente desde txtTitle dentro de saveTask(). |

**Evidencia del problema:**

![Título vacío](img/Captura%20de%20pantalla%202026-12-05%20151938.png)

### 4.6. Corrección de la fecha de vencimiento

| Problema identificado | Solución aplicada |
|---|---|
| El formato yyyy/MM/DD no correspondía al formato utilizado en el formulario. | Se cambió el patrón a dd/MM/yyyy, conservando la función de conversión existente. |

**Evidencia del problema:**

![Formato incorrecto de fecha](img/Captura%20de%20pantalla%202026-12-05%20153343.png)

---

## 5. Gestión de tareas padre y subtareas

### 5.1. Bloqueo de la tarea padre durante la edición

| Problema identificado | Solución aplicada |
|---|---|
| La tarea padre podía habilitarse nuevamente durante la edición. | Se agregó la condición enabled && !isEditMode y se eliminó la asignación duplicada. |

**Evidencia:**

![Bloqueo de tarea padre](img/Captura%20de%20pantalla%202026-12-05%20151007.png)

### 5.2. Conservación de la tarea padre

| Problema identificado | Solución aplicada |
|---|---|
| Al editar una tarea podía modificarse su asociación original. | Se conservó currentParentTaskId durante la actualización de la información. |

**Evidencia:**

![Conservación de tarea padre](img/Captura%20de%20pantalla%202026-12-05%20151120.png)

### 5.3. Control de los campos del formulario

| Problema identificado | Solución aplicada |
|---|---|
| El Spinner de prioridad no estaba contemplado dentro del bloqueo de campos. | Se agregó su control dentro de setFormEnabled(). |
| Existía una instrucción duplicada que habilitaba el Spinner de tareas padre. | Se identificó la instrucción que debía eliminarse para conservar el bloqueo. |

**Evidencia:**

![Control de campos](img/Captura%20de%20pantalla%202026-12-05%20153656.png)

---

## 6. Estadísticas por estado

### 6.1. Actualización de estadísticas

Las estadísticas permiten consultar la cantidad total de tareas y su distribución según los siguientes estados:

- PENDING
- IN_PROGRESS
- COMPLETED
- CANCELLED

| Problema identificado | Solución aplicada |
|---|---|
| Las estadísticas podían quedar desactualizadas al regresar a TaskListActivity. | Se agregó fetchMetrics() dentro de onResume(). |

**Evidencia de la modificación:**

![Actualización de estadísticas](img/Captura%20de%20pantalla%202026-12-05%20154259.png)

### 6.2. Eliminación de consultas duplicadas

| Problema identificado | Solución aplicada |
|---|---|
| Las estadísticas se consultaban desde el bloque init y desde onResume(). | Se centralizó la consulta en onResume(), evitando la petición inicial duplicada. |

**Evidencia del problema:**

![Consulta duplicada](img/Captura%20de%20pantalla%202026-12-05%20191821.png)

### 6.3. Manejo de estadísticas no disponibles

| Problema identificado | Solución aplicada |
|---|---|
| El cálculo alternativo podía utilizar una lista de tareas que todavía no había terminado de cargar. | Se utilizaron las estadísticas proporcionadas por la API y se asignó null cuando no se obtuvieron datos válidos. |
| El cálculo local podía mostrar cantidades que no correspondían a los datos del servidor. | Se eliminó el uso de calculateLocalMetrics(). |

**Método utilizado anteriormente:**

![Cálculo local de estadísticas](img/Captura%20de%20pantalla%202026-12-05%20192008.png)

**Método modificado:**

![Consulta remota de estadísticas](img/Captura%20de%20pantalla%202026-12-05%20191934.png)

### 6.4. Filtro de tareas por estado

La pantalla TaskList permite filtrar las tareas según su estado, facilitando la consulta de los registros.

Las opciones disponibles son:

- Todas las tareas.
- Pendientes.
- En progreso.
- Completadas.
- Canceladas.

El filtro modifica las tareas visibles en la lista, mientras que las estadísticas representan el conjunto general de tareas.

---

## 7. Corrección de hardcoded strings

Durante la revisión del código se identificaron textos definidos directamente en los archivos Kotlin y XML.

Estos textos se trasladaron a los archivos strings.xml correspondientes a los idiomas español e inglés.

| Problema identificado | Solución aplicada |
|---|---|
| Textos definidos directamente en Kotlin. | Se utilizaron recursos mediante getString(). |
| Textos definidos directamente en los layouts. | Se utilizaron referencias mediante @string. |
| Textos de ejemplo en los componentes. | Se utilizó tools:text cuando correspondía únicamente a la vista previa. |
| Mensajes de validación definidos directamente en el ViewModel. | Se trasladaron a los recursos de texto. |
| Textos de las estadísticas definidos directamente en el código. | Se utilizaron recursos de texto con parámetros. |

### 7.1. Textos de productos y tareas padre

**Texto definido directamente en el código:**

![Hardcodeo original](img/Captura%20de%20pantalla%202026-12-05%20150746.png)

**Utilización de recursos de texto:**

![Corrección de hardcodeo](img/Captura%20de%20pantalla%202026-12-05%20150819.png)

### 7.2. Recursos en español e inglés

Se incorporaron los recursos necesarios para los mensajes, etiquetas, opciones y estadísticas de la aplicación.

Las modificaciones se realizaron conservando los colores y el diseño original de las pantallas.

---

## 8. Evidencias de funcionamiento

En este apartado se presentan las pruebas realizadas desde la aplicación Android para comprobar el funcionamiento de las funcionalidades del proyecto.

### 8.1. Registro de tareas

Se comprobó que la aplicación permite registrar una nueva tarea, asignándole automáticamente un ID y estableciendo PENDING como estado inicial.

**Registro exitoso:**

![Registro exitoso](img/Captura%20de%20pantalla%202026-12-05%20210346.png)

**Consulta de la tarea registrada:**

![Tarea registrada](img/Captura%20de%20pantalla%202026-12-05%20210418.png)

### 8.2. Carga de personas

Se comprobó que el formulario muestra las personas disponibles y permite seleccionar a la persona responsable de la tarea.

![Personas disponibles](img/Captura%20de%20pantalla%202026-12-05%20210433.png)

### 8.3. Carga de productos

Se comprobó que el formulario muestra los productos disponibles junto con sus existencias y permite asociarlos a una tarea.

![Productos disponibles](img/Captura%20de%20pantalla%202026-12-05%20210447.png)

### 8.4. Modificación de tareas

Se modificó la descripción de la tarea Prueba2-Alison y se comprobó que los cambios se conservaron al consultar nuevamente la información.

**Tarea antes de la modificación:**

![Tarea original](img/Captura%20de%20pantalla%202026-12-05%20210418.png)

**Mensaje de guardado exitoso:**

![Modificación exitosa](img/Captura%20de%20pantalla%202026-12-05%20210520.png)

**Tarea después de la modificación:**

![Tarea modificada](img/Captura%20de%20pantalla%202026-12-05%20210543.png)

### 8.5. Gestión de subtareas

Se comprobó la disponibilidad de tareas padre en el formulario y la conservación de la asociación después de guardar y consultar una subtarea.

**Listado de tareas padre disponibles:**

![Tareas padre](img/Captura%20de%20pantalla%202026-12-05%20210557.png)

**Subtarea registrada con su tarea padre:**

![Subtarea registrada](img/Captura%20de%20pantalla%202026-12-05%20210418.png)

### 8.6. Estadísticas por estado

Se comprobó la actualización de las estadísticas al cambiar el estado de una tarea de PENDING a IN_PROGRESS.

| Estado | Antes | Después |
|---|---:|---:|
| Total | 72 | 72 |
| PENDING | 41 | 40 |
| IN_PROGRESS | 8 | 9 |
| COMPLETED | 9 | 9 |
| CANCELLED | 14 | 14 |

**Estadísticas antes del cambio:**

![Estadísticas iniciales](img/Captura%20de%20pantalla%202026-12-05%20210626.png)

**Estadísticas después del cambio:**

![Estadísticas actualizadas](img/Captura%20de%20pantalla%202026-12-05%20210653.png)

### 8.7. Filtro por estado

Se comprobó la disponibilidad de las opciones de filtrado y el funcionamiento del filtro IN_PROGRESS, mostrando las tareas correspondientes al estado seleccionado.

**Opciones disponibles:**

![Opciones del filtro](img/Captura%20de%20pantalla%202026-12-05%20210710.png)

**Filtro aplicado:**

![Filtro IN_PROGRESS](img/Captura%20de%20pantalla%202026-12-05%20210718.png)

### 8.8. Validación de la razón de cancelación

Se comprobó que la aplicación impide cancelar una tarea cuando no se indica la razón correspondiente, mostrando un mensaje de validación.

![Razón de cancelación obligatoria](img/Captura%20de%20pantalla%202026-12-05%20210745.png)

### 8.9. Bloqueo de tareas finalizadas

Se comprobó que los campos de las tareas completadas y canceladas se encuentran bloqueados para impedir modificaciones.

**Tarea completada:**

![Tarea COMPLETED bloqueada](img/Captura%20de%20pantalla%202026-12-05%20210838.png)

**Tarea cancelada:**

![Tarea CANCELLED bloqueada](img/Captura%20de%20pantalla%202026-12-05%20210855.png)

### 8.10. Restricción de eliminación de tareas finalizadas

Se comprobó que la aplicación impide eliminar una tarea completada, mostrando un mensaje que indica que las tareas finalizadas no pueden eliminarse ni modificarse.

![Restricción de eliminación](img/Captura%20de%20pantalla%202026-12-05%20210926.png)

### 8.11. Eliminación de tareas

Se comprobó que la aplicación permite eliminar una tarea que cumple las condiciones establecidas, mostrando el mensaje de eliminación exitosa.

![Eliminación exitosa](img/Captura%20de%20pantalla%202026-12-05%20211017.png)

---