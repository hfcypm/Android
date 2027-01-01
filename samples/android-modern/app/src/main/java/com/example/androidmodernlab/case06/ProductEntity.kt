package com.example.androidmodernlab.case06

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val title: String,
    val isFavorite: Boolean = false,
    @ColumnInfo(defaultValue = "'general'") val category: String = "general"
)
