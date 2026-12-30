package com.moodlog.app.domain

import androidx.annotation.StringRes
import com.moodlog.app.R

data class SeedActivity(val key: String, @StringRes val nameRes: Int, val iconKey: String, val order: Int)
data class ActivitySetDef(
    val id: String, @StringRes val titleRes: Int, @StringRes val subtitleRes: Int,
    val iconKey: String, val items: List<SeedActivity>,
)

object ActivitySets {
    private val family = SeedActivity("family", R.string.act_family, "family", 0)
    private val friends = SeedActivity("friends", R.string.act_friends, "friends", 1)
    private val date = SeedActivity("date", R.string.act_date, "date", 2)
    private val workout = SeedActivity("workout", R.string.act_workout, "workout", 3)
    private val sport = SeedActivity("sport", R.string.act_sport, "sport", 4)
    private val earlySleep = SeedActivity("early_sleep", R.string.act_early_sleep, "early_sleep", 5)
    private val healthyFood = SeedActivity("healthy_food", R.string.act_healthy_food, "healthy_food", 6)
    private val rest = SeedActivity("rest", R.string.act_rest, "rest", 7)
    private val movies = SeedActivity("movies", R.string.act_movies, "movies", 8)
    private val reading = SeedActivity("reading", R.string.act_reading, "reading", 9)
    private val games = SeedActivity("games", R.string.act_games, "games", 10)
    private val cleaning = SeedActivity("cleaning", R.string.act_cleaning, "cleaning", 11)
    private val shopping = SeedActivity("shopping", R.string.act_shopping, "shopping", 12)

    val all = listOf(
        ActivitySetDef("emotions", R.string.set_emotions, R.string.set_emotions_sub, "set_emotions", listOf(family, friends, date)),
        ActivitySetDef("sleep", R.string.set_sleep, R.string.set_sleep_sub, "set_sleep", listOf(earlySleep, rest)),
        ActivitySetDef("health", R.string.set_health, R.string.set_health_sub, "set_health", listOf(workout, sport, cleaning)),
        ActivitySetDef("hobby", R.string.set_hobby, R.string.set_hobby_sub, "set_hobby", listOf(movies, reading, games)),
        ActivitySetDef("food", R.string.set_food, R.string.set_food_sub, "set_food", listOf(healthyFood, shopping)),
    )
}
