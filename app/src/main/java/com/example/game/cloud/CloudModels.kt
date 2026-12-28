package com.example.game.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudWorldSaveDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotId: String = "solo_slot_1",
    val seed: Long = 0L,
    val gameDay: Int = 1,
    val timeOfDayHours: Double = 16.5,
    val hardcoreMode: Boolean = false,
    val killsCount: Int = 0,
    val resourcesGatheredCount: Int = 0,
    val payloadJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntryDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Sobrevivente",
    val bestDay: Int = 1,
    val killsCount: Int = 0,
    val questsClaimed: Int = 0,
    val reputation: Int = 10,
    val hardcoreRun: Boolean = false,
    val weekKey: String = "",
    val weeklyScore: Int = 0,
    val badges: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
