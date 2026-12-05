package cr.ac.utn.taskmanager.data.remote

import cr.ac.utn.taskmanager.domain.model.Task
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface TaskApiService {

    // El API también acepta ?status= y ?parentTaskId=; la app filtra en cliente para no perder las estadísticas.
    @GET(ApiEndpoints.TASKS)
    suspend fun getTasks(): Response<ApiResponse<List<Task>>>

    @GET(ApiEndpoints.TASK_BY_ID)
    suspend fun getTaskById(@Path("id") id: Int): Response<ApiResponse<Task>>

    @POST(ApiEndpoints.TASKS)
    suspend fun createTask(@Body task: TaskCreateRequest): Response<ApiResponse<Task>>

    // PUT/DELETE pueden responder 200 o 204 sin cuerpo, por eso ResponseBody.
    @PUT(ApiEndpoints.TASK_BY_ID)
    suspend fun updateTask(@Path("id") id: Int, @Body task: TaskUpdateRequest): Response<ResponseBody>

    @DELETE(ApiEndpoints.TASK_BY_ID)
    suspend fun deleteTask(@Path("id") id: Int): Response<ResponseBody>
}