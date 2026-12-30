package com.moodlog.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.ui.graphics.vector.ImageVector

/** iconKey (из БД / ActivitySets) -> векторная иконка. Неизвестный ключ -> звезда. */
fun activityIcon(key: String): ImageVector = when (key) {
    "family" -> Icons.Filled.FamilyRestroom
    "friends" -> Icons.Filled.Groups
    "date" -> Icons.Filled.Favorite
    "workout" -> Icons.Filled.FitnessCenter
    "sport" -> Icons.Filled.SportsSoccer
    "early_sleep", "set_sleep" -> Icons.Filled.Bedtime
    "healthy_food" -> Icons.Filled.Eco
    "rest" -> Icons.Filled.Weekend
    "movies" -> Icons.Filled.Movie
    "reading" -> Icons.AutoMirrored.Filled.MenuBook
    "games" -> Icons.Filled.SportsEsports
    "cleaning" -> Icons.Filled.CleaningServices
    "shopping" -> Icons.Filled.ShoppingCart
    "set_emotions" -> Icons.Filled.Mood
    "set_health" -> Icons.Filled.LocalHospital
    "set_hobby" -> Icons.Filled.Palette
    "set_food" -> Icons.Filled.Restaurant
    else -> Icons.Filled.Star
}

/** Ключи иконок, доступных в редакторе занятий. */
val ActivityIconKeys = listOf(
    "star", "family", "friends", "date", "workout", "sport", "early_sleep", "healthy_food", "rest",
    "movies", "reading", "games", "cleaning", "shopping", "set_emotions", "set_health", "set_hobby", "set_food",
)
