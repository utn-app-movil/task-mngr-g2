package cr.ac.utn.taskmanager.data.remote

import com.google.gson.JsonArray
import com.google.gson.JsonElement

/**
 * Los catálogos (estados, prioridades, personas) pueden venir como
 *  - ["A","B"]
 *  - [{"id":1,"name":"A"}]
 *  - {"data":[...]}  o  {"datas":[...]}
 * Este parser acepta cualquiera de esas formas.
 */
object LookupParser {

    private val arrayKeys = listOf("data", "datas", "items", "result", "values")
    private val labelKeys = listOf("name", "nombre", "fullname", "description", "descripcion", "label", "value", "title")
    private val idKeys = listOf("id", "personid", "idperson", "value")

    fun extractArray(root: JsonElement?): JsonArray {
        if (root == null || root.isJsonNull) return JsonArray()
        if (root.isJsonArray) return root.asJsonArray
        if (root.isJsonObject) {
            val obj = root.asJsonObject
            for ((key, value) in obj.entrySet()) {
                if (key.lowercase() in arrayKeys && value.isJsonArray) return value.asJsonArray
            }
        }
        return JsonArray()
    }

    fun extractObjectOrSelf(root: JsonElement?): JsonElement? {
        if (root == null || root.isJsonNull) return null
        if (root.isJsonObject) {
            for ((key, value) in root.asJsonObject.entrySet()) {
                if (key.lowercase() in arrayKeys && !value.isJsonNull) return value
            }
        }
        return root
    }

    fun label(el: JsonElement?): String? {
        if (el == null || el.isJsonNull) return null
        if (el.isJsonPrimitive) return el.asString.trim().ifBlank { null }
        if (el.isJsonObject) {
            val entries = el.asJsonObject.entrySet()
            for (wanted in labelKeys) {
                val hit = entries.firstOrNull { it.key.lowercase() == wanted && it.value.isJsonPrimitive }
                if (hit != null && hit.value.asString.isNotBlank()) return hit.value.asString.trim()
            }
        }
        return null
    }

    fun id(el: JsonElement?): Int? {
        if (el == null || !el.isJsonObject) return null
        val entries = el.asJsonObject.entrySet()
        for (wanted in idKeys) {
            val hit = entries.firstOrNull { it.key.lowercase() == wanted && it.value.isJsonPrimitive }
            val number = hit?.value?.asString?.toIntOrNull()
            if (number != null) return number
        }
        return null
    }

    /** Convierte "InProgress", "in_progress", "IN PROGRESS" o "1" al enum correspondiente. */
    fun <E : Enum<E>> toEnum(raw: String?, values: Array<E>): E? {
        if (raw.isNullOrBlank()) return null
        val clean = raw.trim()
        clean.toIntOrNull()?.let { return values.getOrNull(it) }
        val normalized = normalize(clean)
        return values.firstOrNull { normalize(it.name) == normalized }
    }

    private fun normalize(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
}
