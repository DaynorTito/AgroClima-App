package com.example.agroclima.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class PlantWithCrop(
    @Embedded val plant: PlantEntity,
    @Relation(parentColumn = "cropId", entityColumn = "id")
    val crop: CropEntity?
)