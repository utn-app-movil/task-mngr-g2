package cr.ac.utn.taskmanager

import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import cr.ac.utn.taskmanager.data.remote.ApiResponse
import cr.ac.utn.taskmanager.data.remote.LocalDateAdapter
import cr.ac.utn.taskmanager.data.remote.LocalDateTimeAdapter
import cr.ac.utn.taskmanager.domain.model.Person
import cr.ac.utn.taskmanager.domain.model.Product
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.util.util
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class TaskApiGsonUnitTest {

    private val gson = GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, LocalDateAdapter())
        .registerTypeAdapter(LocalDateTime::class.java, LocalDateTimeAdapter())
        .create()

    @Test
    fun serializeTask_formatsDatesAsIsoStrings() {
        val task = Task(
            id = 0,
            title = "Prueba unitaria",
            description = "Verificar formato de fecha",
            dueDate = LocalDate.of(2027, 6, 15),
            creationDate = LocalDate.of(2026, 12, 6),
            status = TaskStatus.PENDING,
            assignedTo = "Juan Pérez",
            priority = TaskPriority.HIGH,
            notes = "Sin observaciones",
            statusChangeDateTime = LocalDateTime.of(2026, 12, 6, 14, 30, 0),
            productId = 1,
            productNombre = "Mouse Inalámbrico"
        )

        val json = gson.toJson(task)
        assertTrue(json.contains("\"dueDate\":\"2027-06-15\""))
        assertTrue(json.contains("\"creationDate\":\"2026-12-06\""))
        assertTrue(json.contains("\"statusChangeDateTime\":\"2026-12-06T14:30:00\""))
        assertTrue(json.contains("\"status\":\"PENDING\""))
        assertTrue(json.contains("\"priority\":\"HIGH\""))
    }

    @Test
    fun deserializeApiResponseTask_mapsDataAndDatesCorrectly() {
        val json = """
            {
              "data": {
                "id": 10,
                "title": "Mantenimiento",
                "description": "Aplicar parches",
                "dueDate": "2027-06-15",
                "creationDate": "2026-12-01",
                "status": "IN_PROGRESS",
                "assignedTo": "Juan Pérez",
                "priority": "CRITICAL",
                "notes": "Notas",
                "parentTaskId": null,
                "cancellationReason": null,
                "statusChangeDateTime": "2026-12-02T10:30:00",
                "productId": 1,
                "productNombre": "Mouse Inalámbrico",
                "statusHistory": [
                  {"status": "PENDING", "dateTime": "2026-12-01T09:00:00"},
                  {"status": "IN_PROGRESS", "dateTime": "2026-12-02T10:30:00"}
                ]
              },
              "responseCode": "TASK_FOUND",
              "message": "Tarea encontrada con éxito."
            }
        """.trimIndent()

        val type = object : TypeToken<ApiResponse<Task>>() {}.type
        val response: ApiResponse<Task> = gson.fromJson(json, type)

        assertEquals("TASK_FOUND", response.responseCode)
        assertNotNull(response.data)
        assertEquals(10, response.data?.id)
        assertEquals(TaskStatus.IN_PROGRESS, response.data?.status)
        assertEquals(TaskPriority.CRITICAL, response.data?.priority)
        assertEquals(LocalDate.of(2027, 6, 15), response.data?.dueDate)
        assertEquals(LocalDateTime.of(2026, 12, 2, 10, 30, 0), response.data?.statusChangeDateTime)
        assertEquals(2, response.data?.statusHistory?.size)
    }

    @Test
    fun deserializePeopleAndProductsAndMetrics_mapsFieldsCorrectly() {
        val peopleJson = """
            {"data":[{"id":1,"name":"Juan Pérez"}],"responseCode":"PEOPLE_FOUND","message":"OK"}
        """.trimIndent()
        val peopleType = object : TypeToken<ApiResponse<List<Person>>>() {}.type
        val peopleResp: ApiResponse<List<Person>> = gson.fromJson(peopleJson, peopleType)
        assertEquals(1, peopleResp.data?.size)
        assertEquals("Juan Pérez", peopleResp.data?.first()?.name)

        val productJson = """
            {"data":[{"id":1,"nombre":"Mouse","categoria":"Tech","precio":15.5,"cantidad":10,"fotoPath":null}],"responseCode":"INFO_FOUND","message":"OK"}
        """.trimIndent()
        val productType = object : TypeToken<ApiResponse<List<Product>>>() {}.type
        val prodResp: ApiResponse<List<Product>> = gson.fromJson(productJson, productType)
        assertEquals(1, prodResp.data?.size)
        assertNull(prodResp.data?.first()?.fotoPath)

        val metricsJson = """
            {"data":{"totalTasks":10,"pendingCount":4,"inProgressCount":3,"completedCount":2,"cancelledCount":1},"responseCode":"METRICS_FOUND","message":"OK"}
        """.trimIndent()
        val metricsType = object : TypeToken<ApiResponse<TaskMetrics>>() {}.type
        val metricsResp: ApiResponse<TaskMetrics> = gson.fromJson(metricsJson, metricsType)
        assertEquals(10, metricsResp.data?.totalTasks)
        assertEquals(4, metricsResp.data?.pendingCount)
    }

    @Test
    fun parseStringToDateModern_parsesDdMmYyyyCorrectly() {
        val parsed = util.parseStringToDateModern("25/12/2026", "dd/MM/yyyy")
        assertEquals(LocalDate.of(2026, 12, 25), parsed)
    }
}
