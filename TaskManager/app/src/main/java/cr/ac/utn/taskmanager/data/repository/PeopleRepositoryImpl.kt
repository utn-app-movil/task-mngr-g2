package cr.ac.utn.taskmanager.data.repository

import com.google.gson.Gson
import cr.ac.utn.taskmanager.data.remote.ApiResponse
import cr.ac.utn.taskmanager.data.remote.PeopleApiService
import cr.ac.utn.taskmanager.domain.model.Person
import cr.ac.utn.taskmanager.domain.repository.IPeopleRepository
import retrofit2.Response

class PeopleRepositoryImpl(
    private val apiService: PeopleApiService
) : IPeopleRepository {

    override suspend fun getPeople(): Result<List<Person>> {
        return try {
            val response = apiService.getPeople()
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()?.data ?: emptyList()
                Result.success(data)
            } else {
                Result.failure(Exception(parseErrorResponse(response)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPersonById(id: Int): Result<Person?> {
        return try {
            val response = apiService.getPersonById(id)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(parseErrorResponse(response)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun <T> parseErrorResponse(response: Response<ApiResponse<T>>): String {
        return try {
            val errorJson = response.errorBody()?.string()
            val errorResponse = Gson().fromJson(errorJson, ApiResponse::class.java)
            errorResponse?.message ?: "Error en el servidor (${response.code()})"
        } catch (e: Exception) {
            "Error en el servidor (${response.code()})"
        }
    }
}
