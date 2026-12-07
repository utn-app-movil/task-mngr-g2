package cr.ac.utn.taskmanager.domain.model

import com.google.gson.annotations.SerializedName

data class Product(
    @SerializedName("id")
    val id: Int = 0,
    @SerializedName("nombre")
    val nombre: String = "",
    @SerializedName("categoria")
    val categoria: String = "",
    @SerializedName("precio")
    val precio: Double = 0.0,
    @SerializedName("cantidad")
    val cantidad: Int = 0,
    @SerializedName("fotoPath")
    val fotoPath: String? = ""
)
