# Documentación del proyecto – Parte 2

Registro de los errores encontrados durante el desarrollo, con su causa y la solución aplicada.

---

## Error 1: El campo `datas` no coincide con la respuesta de la API

La clase declara el campo `datas`, pero la API devuelve `"data"`. Aunque el código compilara, Gson nunca llenaba el campo, así que todo llegaba `null`.

![Error 1](imagenes/Error1.png)

**Solución:** renombrar el campo `datas` a `data`.

![Solución Error 1](imagenes/Error2.png)

---

## Error 2: Interfaz llamada pero nunca creada

Se hace referencia a una interfaz que nunca se creó en el proyecto.

![Error 2](imagenes/Error3.png)

**Solución:** crear la interfaz y agregar el `import` correspondiente.

![Solución Error 2](imagenes/Error4.png)

---

## Error 3: Falta `peopleRepository` en el ViewModel

El ViewModel pide `peopleRepository`, pero la clase solo define repositorios de tareas y productos.

![Error 3](imagenes/Error5.png)

**Solución:** agregar la propiedad `peopleRepository` a la clase.

![Solución Error 3](imagenes/Error6.png)


## Error 4: URL vieja

La URL no es la correcta

![Error 3](imagenes/Error7.png)

**Solución:** agregar la URL correcta.

![Solución Error 3](imagenes/Error8.png)