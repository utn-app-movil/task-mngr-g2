package cr.ac.utn.taskmanager.data.remote

import cr.ac.utn.taskmanager.domain.model.Product
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ProductApiService {

    @GET(ApiEndpoints.PRODUCTS)
    suspend fun getProducts(): Response<ApiResponse<List<Product>>>

    @GET(ApiEndpoints.PRODUCT_BY_ID)
    suspend fun getProductById(@Path("id") id: Int): Response<ApiResponse<Product>>

    @POST(ApiEndpoints.PRODUCTS)
    suspend fun createProduct(@Body product: Product): Response<ApiResponse<Product>>

    @PUT(ApiEndpoints.PRODUCT_BY_ID)
    suspend fun updateProduct(
        @Path("id") id: Int,
        @Body product: Product
    ): Response<ResponseBody>

    @DELETE(ApiEndpoints.PRODUCT_BY_ID)
    suspend fun deleteProduct(@Path("id") id: Int): Response<ResponseBody>
}
