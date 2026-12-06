# Proyecto 2 – TaskManager

## Evidencias de errores y correcciones

**Primer error:** La aplicación no compilaba porque en RetrofitClient.kt
se hacía referencia a la interfaz PeopleApiService, pero aun no existe
en el proyecto.

![Evidencia](evidencias/image1.png)

**Corrección:** Crear el archivo PeopleApiService.kt con los métodos correspondientes.

![Evidencia](evidencias/image2.png)

**Error 2:** se utilizaba la propiedad data, pero en el modelo
ApiResponse.kt estaba definida como datas, entonces nada mas fue agregar
la S

![Evidencia](evidencias/image3.png)

**Corrección:**

![Evidencia](evidencias/image4.png)

**Error 3:** El repositorio peopleRepository no estaba declarado en
TaskManagerApp.kt

![Evidencia](evidencias/image5.png)

**Corrección**: Se agregó la declaración e inicialización de
peopleRepository mediante PeopleRepositoryImpl y
RetrofitClient.peopleApiService.

![Evidencia](evidencias/image6.png)

**Error 4:** Al ingresar a Product Management y Product List, aparecía el
mensaje Site Disabled y no se cargaban los productos.

![Evidencia](evidencias/image7.png)

![Evidencia](evidencias/image8.png)

**Corrección:** Se revisó la dirección de la API en RetrofitClient.kt y
se reemplazó la BASE_URL por la dirección del servidor proporcionado por
el profesor.

![Evidencia](evidencias/image9.png)

![Evidencia](evidencias/image10.png)

**Adicional:** Se agregó la importación de SerializedName y la anotación

@SerializedName("data") sobre la propiedad datas para interpretar
correctamente los datos recibidos desde la API.

![Evidencia](evidencias/image11.png)

**Error 5:** En el archivo TaskApiService.kt, los endpoints de tareas
estaban vacíos, lo que impedía realizar las operaciones mediante la API.

![Evidencia](evidencias/image12.png)

**Corrección:** Se completaron las rutas de los endpoints según la
documentación de Swagger para consultar, crear, modificar y eliminar
tareas, así como consultar las estadísticas.

![Evidencia](evidencias/image13.png)

**Error 6:** En
TaskManagerApp.kt se utilizaba el repositorio local taskRoomRepository
en lugar del repositorio remoto, por lo que las tareas se gestionaban
mediante la base de datos local y no mediante la REST API. Por ende solo
salían así:

![Evidencia](evidencias/image14.png)

![Evidencia](evidencias/image15.png)

**Corrección:** Se reemplazó taskRoomRepository por taskRemoteRepository
para que las operaciones de tareas se realicen mediante la API.

![Evidencia](evidencias/image16.png)

![Evidencia](evidencias/image17.png)

**Error 7:** El dropdownlist AssignTo cargaba inicialmente las personas
desde un archivo JSON local, incumpliendo el requerimiento de obtener
los datos mediante la REST API.

![Evidencia](evidencias/image18.png)

**Corrección:** En TaskActivity.kt, dentro del método setupSpinners(),
se reemplazó util.loadPeopleFromAssets(this) por emptyList(),
permitiendo que las personas se carguen únicamente mediante
observePeople() desde el endpoint GET /api/people.

![Evidencia](evidencias/image19.png)
