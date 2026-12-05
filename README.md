# task-mngr-g2

## Proyecto parte 02

**Documentación:** Luis Ángel Diaz Mora

## Solución de errores

### 1. `PeopleApiService` no existe

**Error:** en `RetrofitClient.kt` y `PeopleRepositoryImpl.kt` se usa `PeopleApiService`, pero nunca se definió. Por eso Android Studio muestra `Unresolved reference`.

**Solución:** creé la interfaz `PeopleApiService` y la importé.

![Error de PeopleApiService](imagenes/Error_01.png)

### 2. `peopleRepository` no existe

**Error:** `PeopleViewModel.kt` solicita `peopleRepository` a `TaskManagerApp`, que no lo declara.

**Solución:** declaré `peopleRepository` en `TaskManagerApp.kt`.

![Error de peopleRepository](imagenes/Error_02.png)

### 3. Nombre incorrecto en `ApiResponse`

**Error:** la clase `ApiResponse` declara `datas`, pero `PeopleRepositoryImpl` y `ProductRepositoryImpl` usan `data`.

**Solución:** quité la "s" y dejé el nombre como `data`.

![Error en ApiResponse](imagenes/Error_03.png)

### 4. Rutas vacías no existe

**Error:** en `TaskApiService.kt` los endpoints estaban como `""`.

**Solución:** se definieron las rutas `api/tasks`, `api/tasks/{id}` y `api/tasks/metrics`.

![Error en ApiResponse](imagenes/Error_04.png)

### 5. URL del servidor incorrecta

**Error:** `RetrofitClient.kt` apuntaba a un servidor distinto al del enunciado.

**Solución:** se actualizó `BASE_URL`.


![Error en ApiResponse](imagenes/Error_05.png)
