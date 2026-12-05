package cr.ac.utn.taskmanager.data.remote

import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

/** Catálogo "Asignado a". Se lee como JsonElement para tolerar distintos formatos de respuesta. */
interface PeopleApiService {

    @GET(ApiEndpoints.PEOPLE)
    suspend fun getPeople(): Response<JsonElement>

    @GET(ApiEndpoints.PEOPLE_BY_ID)
    suspend fun getPersonById(@Path("id") id: Int): Response<JsonElement>
}
