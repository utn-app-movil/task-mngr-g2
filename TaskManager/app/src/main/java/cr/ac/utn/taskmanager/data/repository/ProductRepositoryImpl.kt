package cr.ac.utn.taskmanager.data.repository

import android.util.Log
import com.google.gson.Gson
import cr.ac.utn.taskmanager.data.remote.ApiResponse
import cr.ac.utn.taskmanager.data.remote.ProductApiService
import cr.ac.utn.taskmanager.domain.model.Product
import cr.ac.utn.taskmanager.domain.repository.IProductRepository
import retrofit2.Response

class ProductRepositoryImpl(
    private val apiService: ProductApiService
) : IProductRepository {

    private val tag = "ProductRepository"

    override suspend fun getProducts(): Result<List<Product>> {
        return try {
            val response = apiService.getProducts()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()?.data ?: emptyList())
            } else {
                Result.failure(Exception(parseErrorResponse(response)))
            }
        } catch (e: Exception) {
            Log.e(tag, "getProducts exception", e)
            Result.failure(e)
        }
    }

    override suspend fun getProductById(id: Int): Result<Product?> {
        return try {
            val response = apiService.getProductById(id)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(parseErrorResponse(response)))
            }
        } catch (e: Exception) {
            Log.e(tag, "getProductById exception", e)
            Result.failure(e)
        }
    }

    override suspend fun createProduct(product: Product): Result<Product?> {
        return try {
            val response = apiService.createProduct(product)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(parseErrorResponse(response)))
            }
        } catch (e: Exception) {
            Log.e(tag, "createProduct exception", e)
            Result.failure(e)
        }
    }

    override suspend fun updateProduct(id: Int, product: Product): Result<Product?> {
        return try {
            val response = apiService.updateProduct(id, product)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()?.data)
            } else {
                Result.failure(Exception(parseErrorResponse(response)))
            }
        } catch (e: Exception) {
            Log.e(tag, "updateProduct exception", e)
            Result.failure(e)
        }
    }

    override suspend fun deleteProduct(id: Int): Result<Boolean> {
        return try {
            val response = apiService.deleteProduct(id)
            if (response.isSuccessful) {
                Result.success(true)
            } else {
                Result.failure(Exception(parseErrorResponse(response)))
            }
        } catch (e: Exception) {
            Log.e(tag, "deleteProduct exception", e)
            Result.failure(e)
        }
    }

    // Lee el mensaje que manda el servidor cuando hay error (400, 404, 409...)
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
