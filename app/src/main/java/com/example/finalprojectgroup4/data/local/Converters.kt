package com.example.finalprojectgroup4.data.local

import androidx.room.TypeConverter
import com.example.finalprojectgroup4.data.model.Category

/**
 * Tells Room how to save a Category as text and read it back.
 *
 * Kind: class. Owner: Track B (Ana).
 */
class Converters {

    // Category to text, e.g. "RESTAURANT"
    @TypeConverter
    fun fromCategory(category: Category): String = category.name

    // text to Category; unknown or missing values become OTHER
    @TypeConverter
    fun toCategory(value: String?): Category = Category.fromStored(value)
}