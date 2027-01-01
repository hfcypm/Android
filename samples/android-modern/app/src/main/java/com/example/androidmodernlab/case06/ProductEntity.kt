package com.example.androidmodernlab.case06

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val title: String,
    val isFavorite: Boolean = false,
    val category: String = "general"
)
