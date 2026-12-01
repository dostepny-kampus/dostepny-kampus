/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building.floor

import io.github.dostepnykampus.core.data.room.RoomSummary
import io.github.dostepnykampus.core.data.room.toSummary
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.campus.PLAN_SIGN_TITLES
import java.util.Locale

private const val MAX_FUNCTIONS = 4

private val ROOM_NUMBER = Regex("""(\d+)([^\d/]*)(?:/(\d+))?.*""")

private val ROOM_NUMBER_ORDER =
    compareBy<FloorRoom>(
        { it.parts()?.first ?: Long.MAX_VALUE },
        { it.parts()?.second.orEmpty() },
        { it.parts()?.third ?: -1L },
        { it.number },
    )

private val UNDESCRIBED =
    setOf(
        RoomCategory.CORRIDOR,
        RoomCategory.STAIRCASE,
        RoomCategory.ELEVATOR,
        RoomCategory.TOILET,
        RoomCategory.ACCESSIBLE_TOILET,
    )

/**
 * Nazwa z danych PWr i liczba pomieszczeń.
 *
 * @property name etykieta piętra albo funkcja pomieszczenia z danych PWr
 * @property count liczba pomieszczeń
 */
data class Counted(val name: String, val count: Int)

/**
 * Piętra z pomieszczeniem jednej grupy, od najniższego.
 *
 * @property floors piętra z tym pomieszczeniem i liczbą takich pomieszczeń
 * @property missing etykiety pięter bez niego; pusta lista znaczy „na każdym piętrze”
 */
data class FloorPresence(val floors: List<Counted>, val missing: List<String>)

/**
 * Znak planu na piętrze.
 *
 * @property room identyfikator pomieszczenia znaku z danych planu
 * @property title nazwa znaku planu
 * @property number numer wśród znaków tego rodzaju na piętrze, od 1; `null`, gdy znak jest jedynym tego rodzaju
 * @property liftFloors etykiety pięter windy od najniższego; pusta lista poza windą
 */
data class FloorSign(val room: String, val title: Int, val number: Int?, val liftFloors: List<String>)

/**
 * Sala z numerem na piętrze.
 *
 * @property room identyfikator pomieszczenia z danych planu
 * @property number numer sali z danych PWr
 */
data class FloorRoom(val room: String, val number: String)

/**
 * Opis piętra z funkcji pomieszczeń, znaków planu i numerów sal.
 *
 * @property floor piętro z danych PWr
 * @property functions funkcje pomieszczeń od najczęstszej; pusta lista znaczy piętro bez opisu
 * @property signs znaki planu piętra w kolejności rodzajów znaków planu; pusta lista znaczy piętro bez znaków
 * @property rooms sale z numerem: najpierw liczba, potem litera, potem liczba po ukośniku („37/1, 37/2, 37/10, 38,
 *   38a”), numer bez liczby na końcu; ten sam numer kilku pomieszczeń to jedna sala z pierwszym z nich; pusta lista
 *   znaczy piętro bez numerów
 */
data class FloorDescription(
    val floor: Floor,
    val functions: List<Counted>,
    val signs: List<FloorSign> = emptyList(),
    val rooms: List<FloorRoom> = emptyList(),
)

/**
 * Fakty o piętrach budynku szczegółowego z planów PWr.
 *
 * @property elevator piętra z windą; `null`, gdy plany nie mają windy
 * @property toilet piętra z toaletą dostosowaną; `null`, gdy plany jej nie mają
 * @property floors opisy pięter od najniższego
 */
data class FloorFacts(val elevator: FloorPresence?, val toilet: FloorPresence?, val floors: List<FloorDescription>)

/**
 * Fakty o piętrach [floors] z pomieszczeniami [rooms] (identyfikator piętra → jego plan), jak [floorFactsOf].
 *
 * Wymagania: US16.3, US2.3, NFR-19
 */
fun floorFacts(floors: List<Floor>, rooms: Map<String, RoomList>): FloorFacts =
    floorFactsOf(
        floors = floors,
        rooms = rooms.mapValues { (_, list) -> list.rooms.map(Room::toSummary) },
    )

/**
 * Fakty o piętrach [floors] z pomieszczeniami [rooms] (identyfikator piętra → lista). Opis piętra bierze
 * funkcje poza korytarzem, klatką schodową, windą i toaletami, najwyżej cztery, od najczęstszej; przy równej
 * liczbie w kolejności pierwszego wystąpienia. Znaki piętra to pomieszczenia grup z rodzajów znaków planu,
 * w kolejności tych rodzajów, a w rodzaju w kolejności [rooms]. Sale piętra jak w [FloorDescription.rooms].
 * Piętro bez wpisu nie ma windy, toalety, opisu, znaków ani sal.
 *
 * Wymagania: US16.3, US2.3, US2.4, US16.1, US18.1, NFR-19, NFR-56
 */
internal fun floorFactsOf(floors: List<Floor>, rooms: Map<String, List<RoomSummary>>): FloorFacts {
    val ordered = floors.sortedBy { it.order }
    val descriptions =
        ordered.map { floor ->
            val described = rooms[floor.id].orEmpty().filter { it.category !in UNDESCRIBED }
            val functions = described.groupingBy { it.function }.eachCount()
            val top = functions.entries.sortedByDescending { it.value }.take(MAX_FUNCTIONS)
            FloorDescription(
                floor = floor,
                functions = top.map { Counted(name = it.key, count = it.value) },
                signs = signsOf(rooms = rooms[floor.id].orEmpty(), floors = ordered),
                rooms = numbered(rooms[floor.id].orEmpty()),
            )
        }
    return FloorFacts(
        elevator = presence(ordered, rooms, RoomCategory.ELEVATOR),
        toilet = presence(ordered, rooms, RoomCategory.ACCESSIBLE_TOILET),
        floors = descriptions,
    )
}

private fun signsOf(rooms: List<RoomSummary>, floors: List<Floor>): List<FloorSign> =
    PLAN_SIGN_TITLES.flatMap { (category, title) ->
        val kind = rooms.filter { it.category == category }
        kind.mapIndexed { index, room ->
            FloorSign(
                room = room.id,
                title = title,
                number = (index + 1).takeIf { kind.size > 1 },
                liftFloors = floors.filter { it.id in room.liftFloors }.map { it.label },
            )
        }
    }

private fun numbered(rooms: List<RoomSummary>): List<FloorRoom> =
    rooms
        .asSequence()
        .map { room -> FloorRoom(room = room.id, number = room.number.orEmpty().trim()) }
        .filter { it.number.isNotEmpty() }
        .distinctBy { it.number }
        .sortedWith(ROOM_NUMBER_ORDER)
        .toList()

private fun FloorRoom.parts(): Triple<Long, String, Long?>? {
    val (whole, letter, part) = ROOM_NUMBER.matchEntire(number)?.destructured ?: return null
    return Triple(whole.toLongOrNull() ?: Long.MAX_VALUE, letter.trim().lowercase(Locale.ROOT), part.toLongOrNull())
}

private fun presence(
    floors: List<Floor>,
    rooms: Map<String, List<RoomSummary>>,
    category: RoomCategory,
): FloorPresence? {
    val counts = floors.associateWith { floor -> rooms[floor.id].orEmpty().count { it.category == category } }
    val present = floors.filter { counts.getValue(it) > 0 }
    return FloorPresence(
        floors = present.map { Counted(name = it.label, count = counts.getValue(it)) },
        missing = floors.filter { counts.getValue(it) == 0 }.map { it.label },
    ).takeIf { present.isNotEmpty() }
}

/**
 * Słowa tekstu pięter z windą albo toaletą.
 *
 * @property onFloors „Na piętrach: %1$s.”
 * @property everywhere „Na każdym piętrze: %1$s – %2$s.”
 * @property missing „Nie ma na piętrach: %1$s.”
 * @property and spójnik przed ostatnią pozycją listy
 */
internal data class PresenceWords(val onFloors: String, val everywhere: String, val missing: String, val and: String)

/**
 * Tekst pięter z pomieszczeniem [presence] w słowach [words]: lista pięter z liczbą w nawiasie przy kilku i piętra
 * bez niego albo zakres od najniższego do najwyższego, gdy jest na każdym piętrze.
 *
 * Wymagania: US16.3, NFR-40
 */
internal fun presenceText(presence: FloorPresence, words: PresenceWords): String {
    val floors = presence.floors
    if (presence.missing.isEmpty()) {
        return words.everywhere.format(Locale.ROOT, floors.first().name, floors.last().name)
    }
    val listed = floors.map { if (it.count > 1) "${it.name} (${it.count})" else it.name }
    val present = words.onFloors.format(Locale.ROOT, joined(listed, words.and))
    return "$present ${words.missing.format(Locale.ROOT, joined(presence.missing, words.and))}"
}

/** Pozycje [items] po przecinku, ostatnia po spójniku [and], np. „a, b i c”. */
internal fun joined(items: List<String>, and: String): String =
    if (items.size < 2) items.joinToString() else "${items.dropLast(1).joinToString()} $and ${items.last()}"
