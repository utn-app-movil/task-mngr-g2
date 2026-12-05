package cr.ac.utn.taskmanager.data.repository

import cr.ac.utn.taskmanager.data.remote.ProductApiService
import cr.ac.utn.taskmanager.data.remote.safeApiCall
import cr.ac.utn.taskmanager.data.remote.toApiException
import cr.ac.utn.taskmanager.data.remote.unwrap
import cr.ac.utn.taskmanager.domain.model.Product
import cr.ac.utn.taskmanager.domain.repository.IProductRepository

class ProductRepositoryImpl(
    private val apiService: ProductApiService
) : IProductRepository {

    override suspend fun getProducts(): Result<List<Product>> = safeApiCall {
        apiService.getProducts().unwrap() ?: emptyList()
    }

    override suspend fun getProductById(id: Int): Result<Product?> = safeApiCall {
        val response = apiService.getProductById(id)
        if (response.code() == 404) null else response.unwrap()
    }

    override suspend fun createProduct(product: Product): Result<Product?> = safeApiCall {
        apiService.createProduct(product).unwrap()
    }

    override suspend fun updateProduct(id: Int, product: Product): Result<Product?> = safeApiCall {
        val response = apiService.updateProduct(id, product)
        if (!response.isSuccessful) throw response.toApiException()
        product
    }

    override suspend fun deleteProduct(id: Int): Result<Boolean> = safeApiCall {
        val response = apiService.deleteProduct(id)
        if (!response.isSuccessful) throw response.toApiException()
        true
    }
}
