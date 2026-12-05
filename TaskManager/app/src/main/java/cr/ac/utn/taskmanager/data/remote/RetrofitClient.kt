package cr.ac.utn.taskmanager.data.remote

import com.google.gson.Gson
import cr.ac.utn.taskmanager.BuildConfig
import com.google.gson.GsonBuilder
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class LocalDateAdapter : TypeAdapter<LocalDate>() {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE

    override fun write(out: JsonWriter?, value: LocalDate?) {
        if (value == null) {
            out?.nullValue()
        } else {
            out?.value(value.format(formatter))
        }
    }

    override fun read(reader: JsonReader?): LocalDate? {
        if (reader == null || reader.peek() == JsonToken.NULL) {
            reader?.nextNull()
            return null
        }
        val dateStr = reader.nextString()
        // El API puede devolver "2026-12-10" o "2026-12-10T00:00:00": solo interesa la fecha.
        return if (dateStr.isNullOrBlank()) null else LocalDate.parse(dateStr.take(10), formatter)
    }
}

/** Lee el enum por nombre ("IN_PROGRESS", "InProgress") o por posición (1) y nunca revienta con valores raros. */
class LenientEnumAdapter<E : Enum<E>>(
    private val values: Array<E>,
    private val fallback: E?
) : TypeAdapter<E>() {

    override fun write(out: JsonWriter?, value: E?) {
        if (value == null) out?.nullValue() else out?.value(value.name)
    }

    override fun read(reader: JsonReader?): E? {
        if (reader == null) return fallback
        return when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                fallback
            }
            JsonToken.NUMBER -> values.getOrNull(reader.nextInt()) ?: fallback
            else -> LookupParser.toEnum(reader.nextString(), values) ?: fallback
        }
    }
}

class LocalDateTimeAdapter : TypeAdapter<LocalDateTime>() {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    override fun write(out: JsonWriter?, value: LocalDateTime?) {
        if (value == null) {
            out?.nullValue()
        } else {
            out?.value(value.format(formatter))
        }
    }

    override fun read(reader: JsonReader?): LocalDateTime? {
        if (reader == null || reader.peek() == JsonToken.NULL) {
            reader?.nextNull()
            return null
        }
        val dateTimeStr = reader.nextString()
        if (dateTimeStr.isNullOrBlank()) return null
        return try {
            LocalDateTime.parse(dateTimeStr, formatter)
        } catch (e: Exception) {
            try {
                // Formato con zona/offset: "2026-12-10T10:00:00Z" o "...+00:00"
                java.time.OffsetDateTime.parse(dateTimeStr).toLocalDateTime()
            } catch (e2: Exception) {
                null
            }
        }
    }
}

object RetrofitClient {

    // En producción no se registra el cuerpo de las peticiones (datos de usuarios/tareas).
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
        else HttpLoggingInterceptor.Level.NONE
    }

    // El API está en Azure: tras inactividad la primera llamada puede tardar (arranque en frío).
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val gson: Gson by lazy {
        GsonBuilder()
            .registerTypeAdapter(LocalDate::class.java, LocalDateAdapter())
            .registerTypeAdapter(LocalDateTime::class.java, LocalDateTimeAdapter())
            .registerTypeAdapter(
                TaskStatus::class.java,
                LenientEnumAdapter(TaskStatus.entries.toTypedArray(), TaskStatus.PENDING)
            )
            .registerTypeAdapter(
                TaskPriority::class.java,
                LenientEnumAdapter(TaskPriority.entries.toTypedArray(), TaskPriority.MEDIUM)
            )
            .create()
    }

    private fun buildRetrofit(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()

    private val retrofit: Retrofit by lazy { buildRetrofit(ApiEndpoints.BASE_URL) }
    private val productRetrofit: Retrofit by lazy { buildRetrofit(ApiEndpoints.PRODUCT_BASE_URL) }

    val apiService: ProductApiService by lazy { productRetrofit.create(ProductApiService::class.java) }
    val taskApiService: TaskApiService by lazy { retrofit.create(TaskApiService::class.java) }
    val peopleApiService: PeopleApiService by lazy { retrofit.create(PeopleApiService::class.java) }
}