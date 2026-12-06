# Proyecto 2 - TaskManager

**Estudiante:** Daniel López Barrientos

## Evidencias de solución de errores

### Error 1. URL base incorrecta en RetrofitClient

#### ¿Cómo encontré el error?

Mediante la revisión del archivo RetrofitClient.kt, identifiqué
que la URL base configurada no coincidía con la dirección
de la REST API proporcionada en las instrucciones del proyecto.

#### Evidencia del error

![Error 1](Errores/Error01.png)

#### ¿Cómo solucioné el error?

Modifiqué la constante BASE_URL para utilizar la dirección
de la REST API indicada por el profesor en el Proyecto 2.

#### Evidencia de la solución

![Solución 1](Errores/Solucion01.png)

### Error 2. Nombre incorrecto del atributo en ApiResponse

#### ¿Cómo encontré el error?

Al comparar la clase ApiResponse.kt con la estructura JSON
establecida en la documentación de la API, identifiqué
que el atributo datas no coincidía con el atributo data
retornado por el servidor.

#### Evidencia del error

![Error 2](Errores/Error02.png)

#### ¿Cómo solucioné el error?

Modifiqué el nombre del atributo datas por data para
asegurar que Gson pueda deserializar correctamente
la información recibida desde la API.

#### Evidencia de la solución

![Solución 2](Errores/Solucion02.png)

### Error 3. Endpoints sin definir en TaskApiService

#### ¿Cómo encontré el error?

Durante la revisión de la interfaz TaskApiService.kt,
identifiqué que las anotaciones GET, POST, PUT y DELETE
tenían sus rutas vacías.

Posteriormente, consulté la documentación de Swagger
para identificar los endpoints correspondientes a
cada operación.

#### Evidencia del error

![Error 3](Errores/Error03.png)

#### ¿Cómo solucioné el error?

Completé las rutas de los endpoints en las anotaciones
de Retrofit para permitir la consulta, creación,
actualización y eliminación de tareas, así como
la obtención de estadísticas y el filtrado por estado.

#### Evidencia de la solución

![Solución 3](Errores/Solucion03.png)

### Error 4. Referencias incorrectas al atributo datas

#### ¿Cómo encontré el error?

Al revisar el archivo TaskRemoteRepository.kt después
de modificar la clase ApiResponse, identifiqué que el
repositorio todavía utilizaba la propiedad datas,
la cual ya no existía en el modelo de respuesta.

#### Evidencia del error

![Error 4](Errores/Error04.png)

#### ¿Cómo solucioné el error?

Reemplacé todas las referencias de la propiedad datas
por data, permitiendo acceder correctamente a la
información retornada por la API.

#### Evidencia de la solución

![Solución 4](Errores/Solucion04.png)

### Error 5. Configuración incorrecta del repositorio de tareas

#### ¿Cómo encontré el error?

Al revisar el archivo TaskManagerApp.kt, identifiqué
que la propiedad taskRepository estaba utilizando
TaskRoomRepository en lugar de TaskRemoteRepository.

Esto provocaba que las operaciones realizadas mediante
el repositorio principal utilizaran la base de datos
local en lugar de la REST API.

#### Evidencia del error

![Error 5](Errores/Error05.png)

#### ¿Cómo solucioné el error?

Modifiqué la configuración de taskRepository para
utilizar TaskRemoteRepository, permitiendo que las
operaciones de las tareas se realicen mediante la API.

#### Evidencia de la solución

![Solución 5](Errores/Solucion05.png)

### Error 6. Retorno incorrecto del identificador de una tarea

#### ¿Cómo encontré el error?

Durante la revisión del método addTask del repositorio
remoto, identifiqué que se retornaba el identificador
1L cuando la respuesta del servidor no contenía
la tarea creada.

Esto podía generar referencias incorrectas a otras tareas.

#### Evidencia del error

![Error 6](Errores/Error06.png)

#### ¿Cómo solucioné el error?

Eliminé el identificador predeterminado y agregué
una excepción cuando el servidor no retorna el ID
de la tarea creada, evitando informar una creación
exitosa con un identificador incorrecto.

#### Evidencia de la solución

![Solución 6](Errores/Solucion06.png)

### Error 7. Estado inicial incorrecto al crear una tarea

#### ¿Cómo encontré el error?

Al revisar el método saveTask del archivo TaskViewModel.kt,
identifiqué que las tareas nuevas se enviaban con el estado
COMPLETED, incumpliendo el requerimiento que establece
que deben iniciar en estado PENDING.

#### Evidencia del error

![Error 7](Errores/Error07.png)

#### ¿Cómo solucioné el error?

Modifiqué el estado inicial de COMPLETED a PENDING,
cumpliendo con las reglas de negocio establecidas
en la documentación de la API.

#### Evidencia de la solución

![Solución 7](Errores/Solucion07.png)

### Error 8. Interfaz PeopleApiService faltante

#### ¿Cómo encontré el error?

Durante la ejecución de RetrofitClient.kt y
PeopleRepositoryImpl.kt, identifiqué que ambos archivos
hacían referencia a PeopleApiService, pero la interfaz
no se encontraba definida en el proyecto.

#### Evidencia del error

![Error 8](Errores/Error08.png)

#### ¿Cómo solucioné el error?

Creé la interfaz PeopleApiService dentro del paquete
data.remote, implementando los endpoints GET api/people
y GET api/people/{id} mediante Retrofit.

También agregué la importación correspondiente en
PeopleRepositoryImpl.kt.

#### Evidencia de la solución

![Solución 8](Errores/Solucion08.png)

### Error 9. Repositorio de personas sin configurar

#### ¿Cómo encontré el error?

Al revisar PeopleViewModel.kt, identifiqué que se
intentaba acceder a la propiedad peopleRepository
de TaskManagerApp, pero esta no se encontraba definida.

#### Evidencia del error

![Error 9](Errores/Error09.png)

#### ¿Cómo solucioné el error?

Agregué la propiedad peopleRepository en TaskManagerApp,
utilizando PeopleRepositoryImpl y el servicio de Retrofit
correspondiente para obtener las personas desde la API.

#### Evidencia de la solución

![Solución 9](Errores/Solucion09.png)

### Error 10. Carga de personas mediante archivos locales

#### ¿Cómo encontré el error?

Al revisar PeopleViewModel.kt, identifiqué que el
método loadFallbackPeople obtenía las personas desde
un archivo JSON local cuando la consulta a la API
fallaba o retornaba una lista vacía.

Este comportamiento incumplía el requerimiento de
obtener los datos de los dropdownlist mediante la API.

#### Evidencia del error

![Error 10](Errores/Error10.png)

#### ¿Cómo solucioné el error?

Eliminé el método loadFallbackPeople y la dependencia
de los archivos JSON locales.

Modifiqué loadPeople para obtener las personas
exclusivamente mediante el repositorio remoto.

Además, incorporé estados de carga y mensajes de error
utilizando StateFlow.

#### Evidencia de la solución

![Solución 10](Errores/Solucion10.png)

### Error 12. Título vacío al guardar una tarea

#### ¿Cómo encontré el error?

Durante las pruebas de funcionamiento, intenté registrar
una nueva tarea con todos los campos requeridos. Sin embargo,
la API devolvió el mensaje "El campo 'title' es obligatorio",
a pesar de haber ingresado un título en el formulario.

Al revisar el método saveTask() de TaskActivity.kt,
identifiqué que la variable title se inicializaba con
una cadena vacía, ignorando el valor ingresado por el usuario.

#### Evidencia del error

![Error 12](errores/Error12_Ejecucion.png)

#### ¿Cómo solucioné el error?

Modifiqué la variable title para obtener el texto ingresado
en el campo txtTitle mediante txtTitle.text.toString().trim().

De esta manera, el título ingresado por el usuario se
incluye en el objeto Task que se envía a la REST API.

#### Evidencia de la solución

![Solución 12](errores/Solucion12.png)

### Error 13. Estado incorrecto al actualizar una tarea

#### ¿Cómo encontré el error?

Durante las pruebas de actualización de la tarea con
ID 72, intenté cambiar su estado de PENDING a IN_PROGRESS.

Sin embargo, la API devolvió un mensaje indicando que
una tarea pendiente solo puede moverse a En Progreso
o Cancelada.

Al revisar el método saveTask() de TaskActivity.kt,
identifiqué que la variable selectedStatus tenía
establecido directamente el estado COMPLETED,
ignorando la selección del usuario.

#### Evidencia del error

![Error 13](errores/Error13_Ejecucion.png)

#### ¿Cómo solucioné el error?

Modifiqué la variable selectedStatus para obtener
el estado seleccionado en el Spinner spStatus.

De esta manera, se envía el estado seleccionado
por el usuario y se respetan las reglas de negocio
establecidas por la REST API.

#### Evidencia de la solución

![Solución 13](errores/Solucion13.png)

### Error 14. Prioridad incorrecta al actualizar una tarea

#### ¿Cómo encontré el error?

Durante las pruebas de actualización de la tarea con ID 72,
seleccioné la prioridad MEDIUM. Sin embargo, al consultar
nuevamente la tarea, se mostró la prioridad CRITICAL.

Al revisar el método saveTask() de TaskActivity.kt,
identifiqué que la prioridad se encontraba establecida
directamente en el código.

#### Evidencia del error

![Error 14](errores/Error14_Ejecucion.png)

#### ¿Cómo solucioné el error?

Modifiqué la variable selectedPriority para obtener
la prioridad seleccionada por el usuario en el Spinner
spPriority, en lugar de utilizar un valor fijo.

#### Evidencia de la solución

![Solución 14](errores/Solucion14.png)

### Error 15. Persona asignada incorrectamente al guardar una tarea

#### ¿Cómo encontré el error?

Durante las pruebas de funcionamiento, intenté registrar
una tarea asignada a Carlos Rojas. Sin embargo, la API
devolvió el mensaje "La persona seleccionada no existe".

Al revisar el método saveTask() de TaskActivity.kt,
identifiqué que la variable selectedAssignee tenía
establecido directamente el valor "MArielos", ignorando
la persona seleccionada por el usuario.

#### Evidencia del error

![Error 15](errores/Error15_Ejecucion.png)

#### ¿Cómo solucioné el error?

Modifiqué la variable selectedAssignee para obtener
el valor seleccionado en el Spinner spAssignTo.

De esta manera, se envía a la REST API el nombre de
la persona seleccionada en el formulario, en lugar
de un valor establecido directamente en el código.

#### Evidencia de la solución

![Solución 15](errores/Solucion15.png)

### Error 16. Fecha de vencimiento incorrecta

#### ¿Cómo encontré el error?

Durante las pruebas de actualización de la tarea con ID 72,
seleccioné como fecha de vencimiento el 20/12/2026.

Sin embargo, al consultar nuevamente la tarea, se mostró
la fecha 05/12/2026, correspondiente a la fecha actual.

Al revisar el método saveTask() de TaskActivity.kt,
identifiqué que el formato utilizado para convertir
la fecha era incorrecto y que, cuando la conversión
fallaba, se utilizaba LocalDate.now().

#### Evidencia del error

![Error 16](errores/Error16_Ejecucion.png)

#### ¿Cómo solucioné el error?

Reemplacé la conversión de la fecha por LocalDate.of(),
utilizando las variables dueYear, dueMonth y dueDay,
las cuales almacenan la fecha seleccionada por el usuario.

De esta manera, se evita utilizar incorrectamente
la fecha actual al enviar los datos a la REST API.

#### Evidencia de la solución

![Solución 16](errores/Solucion16.png)

## Consideraciones

Durante el desarrollo del Proyecto 2 se realizaron modificaciones
necesarias para completar la integración con la API REST:

- Configuración de Retrofit para la comunicación con el servidor.
- Sustitución del repositorio local por el repositorio remoto.
- Obtención de personas y productos mediante consultas a la API.
- Eliminación de la dependencia de los datos simulados en JSON.
- Adaptación de los repositorios y ViewModels.
- Conservación de los estados y prioridades como enumeraciones locales.

Estas modificaciones forman parte del proceso de implementación
solicitado y no necesariamente representan errores de programación
del código base.

Durante las pruebas funcionales y el proceso de debugging se
identificaron otros errores que afectaban el funcionamiento de la
aplicación, los cuales fueron corregidos y respaldados mediante
las evidencias correspondientes.

## Mejoras implementadas

Además de la integración con la API REST y la corrección
de los errores identificados, se realizaron las siguientes
mejoras:

- Mejora de la internacionalización
  en inglés y español.

- Mejora de las validaciones de los datos ingresados
  en los formularios.

- Mejora del manejo de mensajes de error y notificaciones
  mostradas al usuario.

- Mejora de la presentación de las estadísticas de tareas
  según el idioma de la aplicación.

- Mejora de la mantenibilidad y organización del código.
