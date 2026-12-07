package cr.ac.utn.taskmanager.domain.model

import com.google.gson.annotations.SerializedName

data class Person(
    @SerializedName("id")
    val id: Int = 0,
    @SerializedName("name")
    val name: String = ""
)
