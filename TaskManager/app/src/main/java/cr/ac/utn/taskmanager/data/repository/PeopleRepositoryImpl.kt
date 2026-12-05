package cr.ac.utn.taskmanager.data.repository

import cr.ac.utn.taskmanager.data.remote.LookupParser
import cr.ac.utn.taskmanager.data.remote.PeopleApiService
import cr.ac.utn.taskmanager.data.remote.safeApiCall
import cr.ac.utn.taskmanager.data.remote.toApiException
import cr.ac.utn.taskmanager.domain.model.Person
import cr.ac.utn.taskmanager.domain.repository.IPeopleRepository

class PeopleRepositoryImpl(
    private val apiService: PeopleApiService
) : IPeopleRepository {

    override suspend fun getPeople(): Result<List<Person>> = safeApiCall {
        val response = apiService.getPeople()
        if (!response.isSuccessful) throw response.toApiException()
        LookupParser.extractArray(response.body()).mapIndexedNotNull { index, element ->
            val name = LookupParser.label(element) ?: return@mapIndexedNotNull null
            Person(id = LookupParser.id(element) ?: (index + 1), name = name)
        }
    }

    override suspend fun getPersonById(id: Int): Result<Person?> = safeApiCall {
        val response = apiService.getPersonById(id)
        if (response.code() == 404) return@safeApiCall null
        if (!response.isSuccessful) throw response.toApiException()
        val element = LookupParser.extractObjectOrSelf(response.body())
        val name = LookupParser.label(element) ?: return@safeApiCall null
        Person(id = LookupParser.id(element) ?: id, name = name)
    }
}
