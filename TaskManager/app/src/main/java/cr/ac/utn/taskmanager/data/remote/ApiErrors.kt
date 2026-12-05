package cr.ac.utn.taskmanager.data.remote

import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Error de negocio/HTTP devuelto por el API, con el mensaje ya listo para mostrar. */
class ApiException(message: String, val code: Int) : Exception(message)

/** Ejecuta una llamada y traduce cualquier fallo a un mensaje entendible para el usuario. */
suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: ApiException) {
        Result.failure(e)
    } catch (e: UnknownHostException) {
        Result.failure(Exception("Sin conexión a internet", e))
    } catch (e: SocketTimeoutException) {
        Result.failure(Exception("El servidor tardó demasiado en responder. Intente de nuevo.", e))
    } catch (e: JsonParseException) {
        Result.failure(Exception("El servidor respondió con un formato inesperado", e))
    } catch (e: IOException) {
        Result.failure(Exception("Error de red: ${e.message ?: "no se pudo conectar"}", e))
    } catch (e: Exception) {
        Result.failure(Exception(e.message ?: "Error inesperado", e))
    }
}

/** Si la respuesta no fue exitosa lanza ApiException; si lo fue devuelve el campo data. */
fun <T> Response<ApiResponse<T>>.unwrap(): T? {
    if (!isSuccessful) throw toApiException()
    return body()?.data
}

/** Construye la excepción leyendo el cuerpo de error (message / title / errors / detail). */
fun Response<*>.toApiException(): ApiException {
    val raw = try {
        errorBody()?.string()
    } catch (e: Exception) {
        null
    }
    return ApiException(extractErrorMessage(raw, code()), code())
}

private fun extractErrorMessage(raw: String?, code: Int): String {
    val default = when (code) {
        400 -> "Solicitud inválida (400)"
        401 -> "No autorizado (401)"
        403 -> "El servidor del API está detenido o no permite el acceso (403)"
        502, 503, 504 -> "El servidor del API no está disponible ($code). Intente más tarde."
        404 -> "No se encontró la información (404)"
        409 -> "Conflicto con los datos existentes (409)"
        in 500..599 -> "Error en el servidor ($code)"
        else -> "Error en el servidor ($code)"
    }
    if (raw.isNullOrBlank()) return default
    return try {
        val obj: JsonObject = JsonParser.parseString(raw).asJsonObject
        val parts = mutableListOf<String>()
        listOf("message", "Message", "title", "detail").forEach { key ->
            val el = obj.get(key)
            if (el != null && el.isJsonPrimitive && el.asString.isNotBlank()) parts.add(el.asString)
        }
        // ASP.NET ValidationProblemDetails: { "errors": { "Campo": ["msg1", "msg2"] } }
        val errors = obj.get("errors")
        if (errors != null && errors.isJsonObject) {
            errors.asJsonObject.entrySet().forEach { (_, v) ->
                if (v.isJsonArray) v.asJsonArray.forEach { parts.add(it.asString) }
                else if (v.isJsonPrimitive) parts.add(v.asString)
            }
        }
        if (parts.isEmpty()) default else parts.distinct().joinToString("\n")
    } catch (e: Exception) {
        if (raw.length < 200) raw else default
    }
}
