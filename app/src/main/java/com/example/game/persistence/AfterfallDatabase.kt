package com.example.game.persistence

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.game.core.BiomeType
import com.example.game.core.BuildingPlacement
import com.example.game.core.BuildingType
import com.example.game.core.BunkerState
import com.example.game.core.GameMode
import com.example.game.core.HospitalState
import com.example.game.core.InventorySlot
import com.example.game.core.PlayerState
import com.example.game.core.PlayerStats
import com.example.game.core.SaveSlotSummary
import com.example.game.core.VehicleEntity
import com.example.game.core.VehicleType
import com.example.game.core.WeatherType
import com.example.game.core.WeeklyChallenges
import com.example.game.core.WeeklyProgress
import com.example.game.core.WorldSnapshot
import com.example.game.world.WeatherSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "world_saves")
data class WorldSaveEntity(
    @PrimaryKey val slotId: String = "solo_main",
    val seed: Long,
    val gameDay: Int,
    val timeOfDayHours: Float,
    val savedAtEpochSec: Long,
    val payloadJson: String,
)

@Dao
interface WorldSaveDao {
    @Query("SELECT * FROM world_saves WHERE slotId = :slotId LIMIT 1")
    fun observeSave(slotId: String = "solo_slot_1"): Flow<WorldSaveEntity?>

    @Query("SELECT * FROM world_saves ORDER BY savedAtEpochSec DESC")
    fun observeAllSaves(): Flow<List<WorldSaveEntity>>

    @Query("SELECT * FROM world_saves WHERE slotId = :slotId LIMIT 1")
    suspend fun getSave(slotId: String = "solo_slot_1"): WorldSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WorldSaveEntity)

    @Query("DELETE FROM world_saves WHERE slotId = :slotId")
    suspend fun delete(slotId: String = "solo_slot_1")
}

@Database(entities = [WorldSaveEntity::class], version = 1, exportSchema = false)
abstract class AfterfallDatabase : RoomDatabase() {
    abstract fun worldSaveDao(): WorldSaveDao

    companion object {
        @Volatile
        private var instance: AfterfallDatabase? = null

        fun getInstance(context: Context): AfterfallDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AfterfallDatabase::class.java,
                    "afterfall_world.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}

object WorldSnapshotCodec {
    fun encode(snapshot: WorldSnapshot): String {
        val root = JSONObject()
        root.put("seed", snapshot.seed)
        root.put("mode", snapshot.mode.name)
        root.put("gameDay", snapshot.gameDay)
        root.put("timeOfDayHours", snapshot.timeOfDayHours.toDouble())
        root.put("weather", snapshot.weather.name)
        root.put("weatherTimer", snapshot.weatherTimer.toDouble())
        root.put("savedAtEpochSec", snapshot.savedAtEpochSec)
        root.put("killsCount", snapshot.killsCount)
        root.put("resourcesGatheredCount", snapshot.resourcesGatheredCount)
        root.put("reputation", snapshot.reputation)

        val techArr = JSONArray()
        snapshot.unlockedTechIds.forEach { techArr.put(it) }
        root.put("unlockedTechIds", techArr)

        val questArr = JSONArray()
        snapshot.claimedQuestIds.forEach { questArr.put(it) }
        root.put("claimedQuestIds", questArr)

        val biomeArr = JSONArray()
        snapshot.visitedBiomes.forEach { biomeArr.put(it.name) }
        root.put("visitedBiomes", biomeArr)
        root.put("fishCaughtCount", snapshot.fishCaughtCount)
        root.put("slotId", snapshot.slotId)
        root.put("isHardcore", snapshot.isHardcore)
        root.put(
            "bunkerState",
            JSONObject().apply {
                put("generatorPowered", snapshot.bunkerState.generatorPowered)
                put("vaultOpened", snapshot.bunkerState.vaultOpened)
                put("bossDefeated", snapshot.bunkerState.bossDefeated)
            }
        )
        root.put(
            "hospitalState",
            JSONObject().apply {
                put("bossDefeated", snapshot.hospitalState.bossDefeated)
                put("cacheLooted", snapshot.hospitalState.cacheLooted)
            }
        )
        root.put(
            "weeklyProgress",
            JSONObject().apply {
                put("weekKey", snapshot.weeklyProgress.weekKey)
                put("weeklyKills", snapshot.weeklyProgress.weeklyKills)
                put("weeklyBuilds", snapshot.weeklyProgress.weeklyBuilds)
                put("startDay", snapshot.weeklyProgress.startDay)
                put("weeklyScore", snapshot.weeklyProgress.weeklyScore)
                put("claimedChallengeIds", JSONArray(snapshot.weeklyProgress.claimedChallengeIds.toList()))
                put("unlockedBadges", JSONArray(snapshot.weeklyProgress.unlockedBadges.toList()))
            }
        )

        val stArr = JSONArray()
        snapshot.storage.forEach { slot ->
            stArr.put(JSONObject().apply {
                put("itemId", slot.itemId); put("quantity", slot.quantity); put("durability", slot.durability)
            })
        }
        root.put("storage", stArr)

        val p = snapshot.player
        val s = p.stats
        root.put(
            "player",
            JSONObject().apply {
                put("x", p.x.toDouble()); put("y", p.y.toDouble()); put("z", p.z.toDouble())
                put("rotationY", p.rotationY.toDouble())
                put("equippedItemId", p.equippedItemId ?: "")
                put("hasRadMask", p.hasRadMask)
                put("hasReinforcedPack", p.hasReinforcedPack)
                put("drivingVehicleId", p.drivingVehicleId ?: "")
                put("isDead", p.isDead)
                put("health", s.health.toDouble()); put("hunger", s.hunger.toDouble())
                put("thirst", s.thirst.toDouble()); put("stamina", s.stamina.toDouble())
                put("sleep", s.sleep.toDouble()); put("bodyTempC", s.bodyTempC.toDouble())
                put("radiation", s.radiation.toDouble())
                put("isBleeding", s.isBleeding); put("isInfected", s.isInfected)
                put("isPoisoned", s.isPoisoned); put("isFractured", s.isFractured)
            }
        )

        val invArr = JSONArray()
        snapshot.inventory.forEach { slot ->
            invArr.put(JSONObject().apply {
                put("itemId", slot.itemId); put("quantity", slot.quantity); put("durability", slot.durability)
            })
        }
        root.put("inventory", invArr)

        val depletedObj = JSONObject()
        snapshot.depletedNodeIds.forEach { (id, timer) -> depletedObj.put(id, timer.toDouble()) }
        root.put("depletedNodes", depletedObj)

        val bldArr = JSONArray()
        snapshot.buildings.forEach { b ->
            bldArr.put(JSONObject().apply {
                put("id", b.id); put("type", b.type.name)
                put("x", b.x.toDouble()); put("y", b.y.toDouble()); put("z", b.z.toDouble())
                put("rotationY", b.rotationY.toDouble()); put("hp", b.hp.toDouble())
                put("level", b.level)
                put("plantedAtEpochSec", b.plantedAtEpochSec)
                put("cropProgress", b.cropProgress.toDouble())
                put("waterStored", b.waterStored.toDouble())
                put("fuelSeconds", b.fuelSeconds.toDouble())
                put("energyStored", b.energyStored.toDouble())
            })
        }
        root.put("buildings", bldArr)

        val vehArr = JSONArray()
        snapshot.vehicles.forEach { v ->
            vehArr.put(JSONObject().apply {
                put("id", v.id); put("type", v.type.name)
                put("x", v.x.toDouble()); put("y", v.y.toDouble()); put("z", v.z.toDouble())
                put("rotationY", v.rotationY.toDouble())
                put("fuel", v.fuel.toDouble()); put("hp", v.hp.toDouble())
            })
        }
        root.put("vehicles", vehArr)
        return root.toString()
    }

    fun decode(json: String): WorldSnapshot {
        val root = JSONObject(json)
        val pObj = root.getJSONObject("player")
        val stats = PlayerStats(
            health = pObj.optDouble("health", 100.0).toFloat(),
            hunger = pObj.optDouble("hunger", 90.0).toFloat(),
            thirst = pObj.optDouble("thirst", 90.0).toFloat(),
            stamina = pObj.optDouble("stamina", 100.0).toFloat(),
            sleep = pObj.optDouble("sleep", 90.0).toFloat(),
            bodyTempC = pObj.optDouble("bodyTempC", 36.6).toFloat(),
            radiation = pObj.optDouble("radiation", 0.0).toFloat(),
            isBleeding = pObj.optBoolean("isBleeding", false),
            isInfected = pObj.optBoolean("isInfected", false),
            isPoisoned = pObj.optBoolean("isPoisoned", false),
            isFractured = pObj.optBoolean("isFractured", false),
        )
        val player = PlayerState(
            x = pObj.optDouble("x", 0.0).toFloat(),
            y = pObj.optDouble("y", 0.0).toFloat(),
            z = pObj.optDouble("z", 6.0).toFloat(),
            rotationY = pObj.optDouble("rotationY", 0.0).toFloat(),
            stats = stats,
            equippedItemId = pObj.optString("equippedItemId", "").ifEmpty { null },
            hasRadMask = pObj.optBoolean("hasRadMask", false),
            hasReinforcedPack = pObj.optBoolean("hasReinforcedPack", false),
            drivingVehicleId = pObj.optString("drivingVehicleId", "").ifEmpty { null },
            isDead = pObj.optBoolean("isDead", false),
        )

        val invList = mutableListOf<InventorySlot>()
        val invArr = root.optJSONArray("inventory") ?: JSONArray()
        for (i in 0 until invArr.length()) {
            val o = invArr.getJSONObject(i)
            invList.add(InventorySlot(o.getString("itemId"), o.getInt("quantity"), o.optInt("durability", 100)))
        }

        val depleted = mutableMapOf<String, Float>()
        root.optJSONObject("depletedNodes")?.let { depObj ->
            val keys = depObj.keys()
            while (keys.hasNext()) { val k = keys.next(); depleted[k] = depObj.optDouble(k, 0.0).toFloat() }
        }

        val buildings = mutableListOf<BuildingPlacement>()
        val bldArr = root.optJSONArray("buildings") ?: JSONArray()
        for (i in 0 until bldArr.length()) {
            val o = bldArr.getJSONObject(i)
            val type = runCatching { BuildingType.valueOf(o.getString("type")) }.getOrDefault(BuildingType.WALL)
            buildings.add(
                BuildingPlacement(
                    id = o.getString("id"), type = type,
                    x = o.optDouble("x", 0.0).toFloat(), y = o.optDouble("y", 0.0).toFloat(), z = o.optDouble("z", 0.0).toFloat(),
                    rotationY = o.optDouble("rotationY", 0.0).toFloat(),
                    hp = o.optDouble("hp", type.maxHp.toDouble()).toFloat(),
                    level = o.optInt("level", 1).coerceIn(1, 3),
                    plantedAtEpochSec = o.optLong("plantedAtEpochSec", 0L),
                    cropProgress = o.optDouble("cropProgress", 0.0).toFloat(),
                    waterStored = o.optDouble("waterStored", 0.0).toFloat(),
                    fuelSeconds = o.optDouble("fuelSeconds", 0.0).toFloat(),
                    energyStored = o.optDouble("energyStored", 0.0).toFloat(),
                )
            )
        }

        val vehicles = mutableListOf<VehicleEntity>()
        val vehArr = root.optJSONArray("vehicles") ?: JSONArray()
        for (i in 0 until vehArr.length()) {
            val o = vehArr.getJSONObject(i)
            val type = runCatching { VehicleType.valueOf(o.getString("type")) }.getOrDefault(VehicleType.PICKUP)
            vehicles.add(
                VehicleEntity(
                    id = o.getString("id"), type = type,
                    x = o.optDouble("x", 0.0).toFloat(), y = o.optDouble("y", 0.0).toFloat(), z = o.optDouble("z", 0.0).toFloat(),
                    rotationY = o.optDouble("rotationY", 0.0).toFloat(),
                    fuel = o.optDouble("fuel", type.maxFuel * 0.65).toFloat(),
                    hp = o.optDouble("hp", type.maxHp.toDouble()).toFloat(),
                )
            )
        }

        val unlockedTech = mutableSetOf<String>()
        val techArr = root.optJSONArray("unlockedTechIds") ?: JSONArray()
        for (i in 0 until techArr.length()) unlockedTech.add(techArr.getString(i))

        val claimedQuests = mutableSetOf<String>()
        val questArr = root.optJSONArray("claimedQuestIds") ?: JSONArray()
        for (i in 0 until questArr.length()) claimedQuests.add(questArr.getString(i))

        val visitedBiomes = mutableSetOf<BiomeType>()
        val biomeArr = root.optJSONArray("visitedBiomes") ?: JSONArray()
        for (i in 0 until biomeArr.length()) {
            runCatching { BiomeType.valueOf(biomeArr.getString(i)) }.getOrNull()?.let { visitedBiomes.add(it) }
        }

        val storageList = mutableListOf<InventorySlot>()
        val stArr = root.optJSONArray("storage") ?: JSONArray()
        for (i in 0 until stArr.length()) {
            val o = stArr.getJSONObject(i)
            storageList.add(InventorySlot(o.getString("itemId"), o.getInt("quantity"), o.optInt("durability", 100)))
        }
        val bObj = root.optJSONObject("bunkerState")
        val bunker = BunkerState(
            generatorPowered = bObj?.optBoolean("generatorPowered", false) ?: false,
            vaultOpened = bObj?.optBoolean("vaultOpened", false) ?: false,
            bossDefeated = bObj?.optBoolean("bossDefeated", false) ?: false,
        )
        val hObj = root.optJSONObject("hospitalState")
        val hospital = HospitalState(
            bossDefeated = hObj?.optBoolean("bossDefeated", false) ?: false,
            cacheLooted = hObj?.optBoolean("cacheLooted", false) ?: false,
        )
        val wObj = root.optJSONObject("weeklyProgress")
        val claimedWk = mutableSetOf<String>()
        val unlockedBadges = mutableSetOf<String>()
        wObj?.optJSONArray("claimedChallengeIds")?.let { arr ->
            for (i in 0 until arr.length()) claimedWk.add(arr.getString(i))
        }
        wObj?.optJSONArray("unlockedBadges")?.let { arr ->
            for (i in 0 until arr.length()) unlockedBadges.add(arr.getString(i))
        }
        val currentWeek = WeeklyChallenges.currentWeekKey()
        val rawWeekly = WeeklyProgress(
            weekKey = wObj?.optString("weekKey", currentWeek)?.ifEmpty { currentWeek } ?: currentWeek,
            weeklyKills = wObj?.optInt("weeklyKills", 0) ?: 0,
            weeklyBuilds = wObj?.optInt("weeklyBuilds", 0) ?: 0,
            startDay = wObj?.optInt("startDay", 1) ?: 1,
            claimedChallengeIds = claimedWk,
            unlockedBadges = unlockedBadges,
            weeklyScore = wObj?.optInt("weeklyScore", 0) ?: 0,
        )
        val gameDay = root.optInt("gameDay", 1)
        val weekly = WeeklyChallenges.normalizeForWeek(rawWeekly, currentWeek, gameDay)

        return WorldSnapshot(
            seed = root.optLong("seed", 204901L),
            mode = runCatching { GameMode.valueOf(root.optString("mode", "SOLO")) }.getOrDefault(GameMode.SOLO),
            gameDay = gameDay,
            timeOfDayHours = root.optDouble("timeOfDayHours", 16.5).toFloat(),
            weather = runCatching { WeatherType.valueOf(root.optString("weather", "CLEAR")) }.getOrDefault(WeatherType.CLEAR),
            weatherTimer = root.optDouble("weatherTimer", 60.0).toFloat(),
            player = player, inventory = invList, depletedNodeIds = depleted,
            buildings = buildings, vehicles = vehicles, unlockedTechIds = unlockedTech,
            claimedQuestIds = claimedQuests,
            visitedBiomes = visitedBiomes,
            fishCaughtCount = root.optInt("fishCaughtCount", 0),
            storage = storageList,
            bunkerState = bunker,
            hospitalState = hospital,
            weeklyProgress = weekly,
            slotId = root.optString("slotId", "solo_slot_1").ifEmpty { "solo_slot_1" },
            isHardcore = root.optBoolean("isHardcore", false),
            reputation = root.optInt("reputation", 10),
            savedAtEpochSec = root.optLong("savedAtEpochSec", System.currentTimeMillis() / 1000L),
            killsCount = root.optInt("killsCount", 0),
            resourcesGatheredCount = root.optInt("resourcesGatheredCount", 0),
        )
    }
}

class AfterfallRepository(private val dao: WorldSaveDao) {
    val slotIds = listOf("solo_slot_1", "solo_slot_2", "solo_slot_3")

    val allSaves: Flow<List<WorldSaveEntity>> = dao.observeAllSaves()

    val slotSummaries: Flow<List<SaveSlotSummary>> = allSaves.map { list ->
        val bySlot = list.associateBy { it.slotId }
        slotIds.mapIndexed { idx, slotId ->
            val entity = bySlot[slotId] ?: if (idx == 0) bySlot["solo_main"] else null
            if (entity != null) {
                val isHardcore = runCatching { JSONObject(entity.payloadJson).optBoolean("isHardcore", false) }.getOrDefault(false)
                val hcTag = if (isHardcore) " • HC" else ""
                SaveSlotSummary(
                    slotId = slotId,
                    label = "Slot ${idx + 1}",
                    exists = true,
                    summary = "Dia ${entity.gameDay} • ${WeatherSystem.formatClock(entity.timeOfDayHours)}$hcTag • S${entity.seed}",
                    isHardcore = isHardcore,
                )
            } else {
                SaveSlotSummary(slotId = slotId, label = "Slot ${idx + 1}", exists = false, summary = "Vazio")
            }
        }
    }

    val savedWorldSummary: Flow<WorldSaveEntity?> = allSaves.map { it.firstOrNull() }
    val hasSave: Flow<Boolean> = savedWorldSummary.map { it != null }

    suspend fun saveWorld(snapshot: WorldSnapshot, slotId: String = snapshot.slotId) = withContext(Dispatchers.IO) {
        val stamped = snapshot.copy(slotId = slotId)
        val json = WorldSnapshotCodec.encode(stamped)
        dao.upsert(WorldSaveEntity(slotId, stamped.seed, stamped.gameDay, stamped.timeOfDayHours, stamped.savedAtEpochSec, json))
    }

    suspend fun loadWorld(slotId: String = "solo_slot_1"): WorldSnapshot? = withContext(Dispatchers.IO) {
        val entity = dao.getSave(slotId)
            ?: (if (slotId == "solo_slot_1") dao.getSave("solo_main") else null)
            ?: return@withContext null
        runCatching {
            val raw = WorldSnapshotCodec.decode(entity.payloadJson)
            applyOfflineProgress(raw.copy(slotId = slotId))
        }.getOrNull()
    }

    suspend fun importCloudSnapshot(payloadJson: String, slotId: String): WorldSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = WorldSnapshotCodec.decode(payloadJson).copy(slotId = slotId)
            val entity = WorldSaveEntity(slotId, raw.seed, raw.gameDay, raw.timeOfDayHours, raw.savedAtEpochSec, WorldSnapshotCodec.encode(raw))
            dao.upsert(entity)
            applyOfflineProgress(raw)
        }.getOrNull()
    }

    suspend fun deleteSave(slotId: String = "solo_slot_1") = withContext(Dispatchers.IO) {
        dao.delete(slotId)
        if (slotId == "solo_slot_1") dao.delete("solo_main")
    }

    private fun applyOfflineProgress(raw: WorldSnapshot): WorldSnapshot {
        val offlineSec = ((System.currentTimeMillis() / 1000L) - raw.savedAtEpochSec).coerceAtLeast(0L).toFloat()
        val updatedBuildings = raw.buildings.map { b ->
            when {
                b.type.isFarmPlot -> b.copy(cropProgress = (b.cropProgress + offlineSec / 180f).coerceIn(0f, 1f))
                b.type.isAnimalPen -> b.copy(cropProgress = (b.cropProgress + offlineSec / 150f).coerceIn(0f, 1f))
                b.type.producesWater -> b.copy(waterStored = (b.waterStored + offlineSec / 90f).coerceIn(0f, 3f))
                else -> b
            }
        }
        return raw.copy(buildings = updatedBuildings)
    }
}
