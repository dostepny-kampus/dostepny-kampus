/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.database.room

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

/**
 * Pomieszczenie piętra bez geometrii, do faktów o piętrach.
 *
 * Wymagania: US2.4, US16.3, NFR-56
 *
 * @property floor identyfikator piętra
 * @property id identyfikator pomieszczenia
 * @property number numer z danych PWr; `null`, gdy plan go nie podaje
 * @property category nazwa grupy funkcji z kontraktu API, np. `ELEVATOR`
 * @property function funkcja z danych PWr
 * @property labelLongitude długość geograficzna punktu podpisu
 * @property labelLatitude szerokość geograficzna punktu podpisu
 * @property liftFloorsJson piętra windy jako tablica JSON identyfikatorów; `null` poza windą
 */
public data class FloorRoomFact(
    @ColumnInfo(name = "floor_id") val floor: String,
    val id: String,
    val number: String?,
    val category: String,
    val function: String,
    @ColumnInfo(name = "label_longitude") val labelLongitude: Double,
    @ColumnInfo(name = "label_latitude") val labelLatitude: Double,
    @ColumnInfo(name = "lift_floors_json") val liftFloorsJson: String?,
)

/** Odczyt i zapis kopii planów pięter i ich pomieszczeń. Wymagania: US16.1, NFR-10 */
@Dao
public interface FloorPlanDao : FloorPlanRows {
    /** Piętra budynku [building] od najniższego; pusta lista, gdy telefon nie ma jego planu. */
    @Query("SELECT * FROM floor_plans WHERE building_symbol = :building ORDER BY sort_order")
    public suspend fun floors(building: String): List<FloorPlanEntity>

    /** Plan piętra [floor] budynku [building] albo `null`, gdy telefon go nie ma. */
    @Query("SELECT * FROM floor_plans WHERE building_symbol = :building AND floor_id = :floor")
    public suspend fun plan(building: String, floor: String): FloorPlanEntity?

    /** Pomieszczenia piętra [floor] budynku [building] w kolejności identyfikatorów. */
    @Query("SELECT * FROM floor_rooms WHERE building_symbol = :building AND floor_id = :floor ORDER BY id")
    public suspend fun rooms(building: String, floor: String): List<FloorRoomEntity>

    /** Pomieszczenia budynku [building] bez geometrii w kolejności pięter i identyfikatorów. */
    @Query(
        "SELECT floor_id, id, number, category, function, label_longitude, label_latitude, lift_floors_json " +
            "FROM floor_rooms " +
            "WHERE building_symbol = :building ORDER BY floor_id, id",
    )
    public suspend fun roomFacts(building: String): List<FloorRoomFact>

    /** Znacznik `ETag` planu budynku [building] z kopii; `null`, gdy kopia go nie ma. */
    @Query("SELECT tag FROM floor_plan_tags WHERE building_symbol = :building")
    public suspend fun tag(building: String): String?

    /**
     * Zastępuje cały plan budynku [building] planami [plans] i pomieszczeniami [rooms] wszystkich pięter w jednej
     * transakcji: piętro, którego serwer już nie podaje, znika z kopii. Znacznik [tag] (`ETag` planu) zastępuje
     * poprzedni; `null` usuwa go, więc następny import pobierze plan w całości.
     */
    @Transaction
    public suspend fun replace(
        building: String,
        plans: List<FloorPlanEntity>,
        rooms: List<FloorRoomEntity>,
        tag: String? = null,
    ) {
        deleteRooms(building)
        deletePlans(building)
        deleteTag(building)
        insertPlans(plans)
        insertRooms(rooms)
        tag?.let { insertTag(FloorPlanTagEntity(building = building, tag = it)) }
    }
}

/** Pojedyncze kroki zapisu w [FloorPlanDao.replace]; poza nim nie są używane. */
public interface FloorPlanRows {
    /** Usuwa pomieszczenia budynku [building]. */
    @Query("DELETE FROM floor_rooms WHERE building_symbol = :building")
    public suspend fun deleteRooms(building: String)

    /** Usuwa plany pięter budynku [building]. */
    @Query("DELETE FROM floor_plans WHERE building_symbol = :building")
    public suspend fun deletePlans(building: String)

    /** Usuwa znacznik planu budynku [building]. */
    @Query("DELETE FROM floor_plan_tags WHERE building_symbol = :building")
    public suspend fun deleteTag(building: String)

    /** Dopisuje znacznik planu budynku. */
    @Insert
    public suspend fun insertTag(tag: FloorPlanTagEntity)

    /** Dopisuje plany pięter. */
    @Insert
    public suspend fun insertPlans(plans: List<FloorPlanEntity>)

    /** Dopisuje pomieszczenia. */
    @Insert
    public suspend fun insertRooms(rooms: List<FloorRoomEntity>)
}
