package cr.ac.utn.taskmanager.data.remote

/**
 * Único lugar donde viven las URLs del API (según el OpenAPI "TaskManager REST API 1.2.0").
 * Estados y prioridades NO tienen endpoint: el contrato los define como enums
 * (schemas TaskStatus y Priority), por eso se toman de TaskStatus / TaskPriority.
 */
object ApiEndpoints {
    // Host que publica el Swagger del curso. El host anterior (apiproduct-d4aefnf0h9gscvc4...)
    // respondió "403 Site Disabled / This web app is stopped" en Logcat (evidencia E21).
    const val BASE_URL = "https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/"
    const val PRODUCT_BASE_URL = BASE_URL

    const val TASKS = "api/tasks"
    const val TASK_BY_ID = "api/tasks/{id}"
    const val TASK_METRICS = "api/tasks/metrics"

    const val PRODUCTS = "api/products"
    const val PRODUCT_BY_ID = "api/products/{id}"

    const val PEOPLE = "api/people"
    const val PEOPLE_BY_ID = "api/people/{id}"
}
