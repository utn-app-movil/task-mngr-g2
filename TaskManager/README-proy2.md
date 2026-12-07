# Proyecto en clase 2 - Minor Godoy

## Cambios Realizados/Errores:

**1.** ApiResponse no coincide con la API esta estaría definida como "datas" bastaría con cambiarlo a data para que coincida con el formato.

![alt text](images/cambio1-1.png)

![alt text](images/cambio1-2.png)

![alt text](images/cambio1-3.png)

**2.** Se creo el archivo "PeopleApiService" siguiendo el patron de ProductApiService de cara a utilizar las rutas mostradas en el Swagger

![alt text](images/cambio2-1.png)

**3.** El archivo TaskApiService no contenia las rutas reales de lo endpoints de la API compartida por el profesor por lo que fueron agregados asi ya no apuntando hacia la raíz de servidor sino hacia /api/tasks

![alt text](images/cambio3-1.png)

![alt text](images/cambio3-2.png)

**4.** Se reemplazaron los ".datas" en el archivo TaskRemoteRepository por ".data" al igual que como se hizo en el archivo ApiResponse para que coincidiese con el formato de la API (líneas cambiadas: 24,37,55,67,95) en las 5 se hizo lo mismo
 
![alt text](images/cambio4-1.png)
 
**5.** Se cambio taskRepository en TaskManagerApp esto porque utilizaba **taskRoomRepository** lo que hacía que utilizara la DB local por lo que se cambió a **TaskRemoteRepository** haciendo que se consuma la API dada por el profesor
 
![alt text](images/cambio5-1.png)
 
![alt text](images/cambio5-2.png)
 
**6.** Se corrigio un error en el compilado debido a que PeopleViewModel referenciaba peopleRepository pero este no estaba declarado. Se arreglo agregando/declarando peopleRepository en TaskManagerApp
 
![alt text](images/cambio6-1.png)
 
![alt text](images/cambio6-2.png)
 
**7.** Se cambio la URL que estaba en RetrofitClient a la que dio el profesor via campus
 
![alt text](images/cambio7-1.png)
 
## Errores
 
**1.** Cuando se crea una tarea esta fuerza su estado a completado en vez de pendiente como debería de ser. Esto se arregla cambiado el valor COMPLETED a PENDING
 
![alt text](images/error1-1.png)
 
![alt text](images/error1-2.png)
 
**2.** Se eliminaron lo archivos harcodeados en saveTask en el archivo TaskActivity que causaban errores de datos incompletos
 
![alt text](images/error2-1.png)
 
![alt text](images/error2-2.png)
 
**3.** El archivo people.json era de donde se obtenían los datos que rellenaban los dropdowns lo cuales por instrucción deben de llenarse vía API
 
![alt text](images/error3-1.png)
 
TaskActivity en selectable people
 
![alt text](images/error3-2.png)
 
![alt text](images/error3-3.png)
 
PeopleViewModel en loadPeople
 
![alt text](images/error3-4.png)
 
![alt text](images/error3-5.png)


## Pruebas

### Muestra de datos

![alt text](images/muestra1.png)
 ![alt text](images/muestra2.png)
 
![alt text](images/muestra3.png)
![alt text](images/muestra4.png)


### Tarea Creada

![alt text](images/tareacre.png)

### Tarea modificada

![alt text](images/tareamod.png)


