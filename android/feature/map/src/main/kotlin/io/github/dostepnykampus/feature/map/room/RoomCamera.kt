/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.geo.allRings
import io.github.dostepnykampus.core.model.GeoArea
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.room.FoundRoom
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.MapInset
import io.github.dostepnykampus.feature.map.camera.choice.PlanTouchMove
import io.github.dostepnykampus.feature.map.camera.choice.ShownCamera
import io.github.dostepnykampus.feature.map.camera.dpPerDegree
import io.github.dostepnykampus.feature.map.camera.mercatorY
import io.github.dostepnykampus.feature.map.camera.shiftedNorth
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.entrance.PIN_HEIGHT_DP
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.plan.MapPanel
import kotlin.math.PI

private const val REVEAL_MARGIN_DP = 16.0
private const val HALF_TURN_DEGREES = 180.0

/**
 * Model kamery karty sali i znaku planu: czynności osoby wchodzą tu, a widok i krawędzie mapy z [shown] z chwili
 * przed czynnością ([seen], [seenInset]) i wysokość karty z pierwszego pomiaru w czynności ([held]) wychodzą. Czynność
 * to polecenie budynku, dotknięcie znaku planu albo nowe okno mapy ([begin]). Dotknięcie sali zostaje, aż zamknie się
 * otwarta karta; karta otwiera się chwilę po dotknięciu, gdy czeka na drogę. Nie jest stanem kompozycji.
 *
 * Wymagania: US18.1, US18.2, US16.1, US2.8, NFR-56
 */
internal class RoomCameraModel(private val shown: ShownCamera) {
    /** Widok i plan z chwili przed bieżącą czynnością; `null`, gdy mapa jeszcze nie stała. */
    var seen: SeenPlan? = null
        private set

    /** Dopełnienie kamery z chwili przed bieżącą czynnością. */
    var seenInset = MapInset()
        private set

    /** Wysokość karty albo arkusza z pierwszego niezerowego pomiaru w bieżącej czynności, w pikselach. */
    var held = 0
        private set

    private var tapped: String? = null
    private var isOpen = false
    private var act: Any? = NO_ACT

    /**
     * Czynność [next] (polecenie budynku i znak planu) przy planie [plan]: nowa czynność zapisuje widok
     * i dopełnienie z tej chwili i zaczyna pomiar karty od nowa; ta sama nic nie zmienia.
     */
    fun begin(next: Any?, plan: String?) {
        if (next == act) return
        act = next
        seen = shown.camera?.let { SeenPlan(camera = it, plan = plan) }
        seenInset = shown.edges
        held = 0
    }

    /** Pomiar karty albo arkusza [cover] w pikselach; zostaje pierwszy niezerowy w czynności. */
    fun measure(cover: Int) {
        held = held.heldWith(cover = cover)
    }

    /** Scena [scene] pokazuje dotknięte na mapie: arkusz znaku albo kartę dotkniętej sali bez kroku. */
    fun isTouched(scene: RoomScene): Boolean =
        scene.isSign || scene.room?.run { card.step == null && card.found.room.id == tapped } == true

    /** Karta otwarta ([isOpenNow]) albo nie: zamknięcie otwartej karty kasuje dotknięcie. */
    fun follow(isOpenNow: Boolean) {
        if (isOpen && !isOpenNow) tapped = null
        isOpen = isOpenNow
    }

    /** Sala [roomId] dotknięta na planie. */
    fun tap(roomId: String) {
        tapped = roomId
    }

    private companion object {
        val NO_ACT = Any()
    }
}

/**
 * Dotknięcie sali lub znaku ([isSign]): odpowiedź kamery [move], dopełnienie [held].
 *
 * Wymagania: US18.1, US16.1, US2.8, NFR-56
 */
internal data class PlanTouch(
    val move: PlanTouchMove = PlanTouchMove.NONE,
    val held: MapInset? = null,
    val isSign: Boolean = false,
)

/**
 * Kamera karty sali albo arkusza znaku planu na mapie dla jednej czynności osoby (otwarcie sali, wybór kroku,
 * dotknięcie znaku): widok [camera], karta albo arkusz wysoki na [kept] pikseli z pierwszego pomiaru w tej
 * czynności i dół mapy [mapCover] bieżąco dla przycisków. Karta albo arkusz po dotknięciu na planie ([touch]) leży
 * nad mapą z dopełnieniem kamery sprzed dotknięcia, więc obraz mapy stoi.
 *
 * Wymagania: US18.1, US18.2, US16.1, US2.8, NFR-56
 */
internal class RoomView(
    val camera: MapCamera?,
    private val kept: Int,
    val mapCover: Dp,
    private val touch: PlanTouch,
    private val model: RoomCameraModel,
) {
    /** Dół mapy zasłonięty kartą albo arkuszem dla dopełnienia kamery w pikselach. */
    val cover: Int get() = kept

    /** Odpowiedź kamery na dotknięcie na planie: mapa stoi albo odsłania dotknięty obiekt nad arkuszem. */
    val touchMove: PlanTouchMove get() = touch.move

    /** Dopełnienie kamery sprzed dotknięcia na planie, które zostaje przy dotkniętym; `null` poza dotknięciem. */
    val heldInset: MapInset? get() = touch.held

    /** Widok karty sali; `null` przy arkuszu znaku planu. */
    val roomCamera: MapCamera? get() = camera.takeUnless { touch.isSign }

    /** Widok po dotknięciu znaku planu; `null` bez arkusza znaku. */
    val signCamera: MapCamera? get() = camera.takeIf { touch.isSign }

    /** Otwarcie przez [open] sali dotkniętej na planie; ta sala nie rusza potem kamery. */
    fun tapped(open: (FoundRoom) -> Unit): (FoundRoom) -> Unit =
        { found ->
            model.tap(found.room.id)
            open(found)
        }
}

/** Okno mapy karty sali: szerokość [width] i wysokość [height] mapy w px, karta na mapie ([isOnMap]). */
private data class RoomWindow(val width: Int, val height: Int, val isOnMap: Boolean)

/** Czynność kamery sali: polecenie budynku [command], znak planu [sign] i okno mapy [window]. */
private data class RoomAct(val command: Long?, val sign: Any?, val window: RoomWindow)

/** Znak [key] w [point] (pinezka [aboveDp], podpis [belowDp]), z odsunięciem [besideOffset] od [besideMinZoom]. */
internal data class SignReveal(
    val key: Any,
    val point: GeoPoint,
    val aboveDp: Double = PIN_HEIGHT_DP,
    val belowDp: Double,
    val besideOffset: Pair<Double, Double>? = null,
    val besideMinZoom: Double = Double.POSITIVE_INFINITY,
)

/**
 * Karta sali [room] przy mapie: na mapie ([isOnMap], z boku: [isBeside]) albo na cały ekran, plan piętra [plan],
 * pomieszczenie [sign] znaku planu albo znak [signPoint] z arkuszem nad mapą o szerokości [width] px.
 *
 * Wymagania: US18.1, US18.2, US16.1
 */
internal data class RoomScene(
    val room: OpenRoom?,
    val isOnMap: Boolean,
    val plan: ShownPlan?,
    val sign: String? = null,
    val signPoint: SignReveal? = null,
    val width: Int = 0,
    val isBeside: Boolean = false,
) {
    /** Prawda dla dowolnego znaku z arkuszem nad mapą. */
    val isSign: Boolean get() = signPoint != null || sign != null

    /** Klucz czynności otwierającej arkusz znaku. */
    val signKey: Any? get() = signPoint?.key ?: sign
}

/**
 * Widok karty [scene] przy zaznaczeniu [focus], ostatnim widoku mapy [shown] i dole mapy zasłoniętym według [panel].
 * Czynność (polecenie [MapFocus.Building.command], znak z pinezką, nowe okno mapy po obrocie i zmianie czcionki) widzi
 * widok, dopełnienie kamery i plan z chwili przed nią, a wysokość karty z pierwszego pomiaru z drogą, a arkusza znaku
 * z pierwszego pomiaru ([heldWith]), więc późniejsza zmiana wysokości nie rusza mapy. Dotknięta sala i dotknięty znak
 * nie zmieniają ani widoku, ani dopełnienia kamery; tylko gdy karta albo arkusz je zasłoni, mapa wysoka na [height]
 * pikseli przesuwa się w górę.
 *
 * Wymagania: US18.1, US18.2, US16.1, US2.8, NFR-56
 */
@Composable
internal fun rememberRoomView(
    shown: ShownCamera,
    scene: RoomScene,
    focus: MapFocus?,
    panel: MapPanel,
    height: Int,
): RoomView {
    val (room, isOnMap, plan) = scene
    val model = remember(shown) { RoomCameraModel(shown) }
    val window = RoomWindow(width = scene.width, height = height, isOnMap = isOnMap)
    val command = (focus as? MapFocus.Building)?.command
    model.begin(next = RoomAct(command = command, sign = scene.signKey, window = window), plan = plan?.building)
    model.measure(cover = panel.cover.takeIf { scene.isSign } ?: panel.wayCover)
    model.follow(isOpenNow = room != null)
    val seen = model.seen
    val seenInset = model.seenInset
    val kept = if (isOnMap || scene.isSign) model.held else panel.cover
    val isTouched = model.isTouched(scene)
    val density = LocalDensity.current
    val keptDp = with(density) { kept.toDp() }
    val screen = density.tapScreen(map = with(density) { height.toDp() }, inset = seenInset, card = keptDp)
    val widthDp = scene.width / density.density.toDouble()
    val seenTap = seen?.takeIf { isTouched }
    val tap = seenTap?.tappedMove(scene = scene, screen = screen, widthDp = widthDp, isWait = scene.isSign && kept == 0)
    val searched =
        room?.cameraForRoom(
            isRoomOnMap = isOnMap,
            cover = keptDp,
            seen = seen,
            isTapped = isTouched,
            isBeside = scene.isBeside,
        )
    val mapCover = with(density) { panel.cover.toDp() }.takeIf { isOnMap } ?: 0.dp
    val touch =
        PlanTouch(
            move = tap?.run { if (isJump) PlanTouchMove.STAY else PlanTouchMove.REVEAL } ?: PlanTouchMove.NONE,
            held = seenInset.takeIf { isTouched },
            isSign = scene.isSign,
        )
    return RoomView(camera = tap?.camera ?: searched, kept = kept, mapCover = mapCover, touch = touch, model = model)
}

private fun SeenPlan.tappedMove(scene: RoomScene, screen: TapScreen, widthDp: Double, isWait: Boolean): TappedView {
    if (isWait) return TappedView(camera = camera, isJump = true)
    val shown = scene.signPoint?.let { camera.revealing(sign = it, screen = screen, widthDp = widthDp) }
    return shown?.let { TappedView(camera = it, isJump = it == camera) }
        ?: tapped(area = scene.touchedArea(), screen = screen)
}

/**
 * Obrys dotkniętego na planie: pomieszczenia znaku planu na pokazanym piętrze, a bez arkusza znaku sali z karty;
 * `null`, gdy takiego pomieszczenia nie ma. Wymagania: US16.1, US18.1
 */
internal fun RoomScene.touchedArea(): GeoArea? {
    val shown = plan?.run { rooms[floor]?.rooms }
    return sign?.let { id -> shown?.firstOrNull { it.id == id }?.geometry } ?: room?.run { card.found.room.geometry }
}

/**
 * Ekran mapy przy dotkniętej sali: mapa wysoka na [map], dopełnienie kamery [top] u góry i [bottom] u dołu, które
 * zostaje, i karta u dołu wysoka na [card], która leży nad mapą.
 */
internal data class TapScreen(val map: Dp, val top: Dp, val bottom: Dp, val card: Dp)

/** Ekran mapy wysokiej na [map] z dopełnieniem kamery [inset] w pikselach i kartą wysoką na [card]. */
internal fun Density.tapScreen(map: Dp, inset: MapInset, card: Dp): TapScreen =
    TapScreen(map = map, top = inset.top.toFloat().toDp(), bottom = inset.bottom.toFloat().toDp(), card = card)

/**
 * Widok [camera] po dotknięciu sali; [isJump], gdy to widok sprzed dotknięcia, czyli kamera nie rusza się wcale.
 * Wymagania: US18.1, US2.8, NFR-56
 */
internal data class TappedView(val camera: MapCamera, val isJump: Boolean)

/**
 * Widok po dotknięciu sali [area] na ekranie [screen]: widok sprzed dotknięcia, a gdy karta zasłoni salę, ten widok
 * przesunięty w górę ([revealing]). Wymagania: US18.1, US2.8, NFR-56
 */
internal fun SeenPlan.tapped(area: GeoArea?, screen: TapScreen): TappedView {
    val shown = camera.revealing(area = area, screen = screen)
    return TappedView(camera = shown, isJump = shown == camera)
}

/**
 * Widok, w którym sala [area] zasłonięta kartą ekranu [screen] stoi dolnym brzegiem 16 dp nad kartą, a górnym
 * najwyżej 16 dp pod górnym dopełnieniem. Środek widoku stoi na środku mapy między dopełnieniami. Ruch jest tylko
 * w pionie i bez zmiany powiększenia. Sala cała widoczna nad kartą, ucięta brzegiem mapy albo bez konturu zostaje.
 *
 * Wymagania: US18.1, US2.8, NFR-56
 */
internal fun MapCamera.revealing(area: GeoArea?, screen: TapScreen): MapCamera {
    val latitudes = area?.run { allRings().flatten().map { it.latitude } }.orEmpty()
    val south = latitudes.minOrNull() ?: return this
    val perRadian = dpPerDegree(zoom) * HALF_TURN_DEGREES / PI
    val middle = mercatorY(center.latitude)
    val map = screen.map.value.toDouble()
    val upper = screen.top.value.toDouble()
    val centerDp = upper + (map - upper - screen.bottom.value) / 2
    val bottom = centerDp + (middle - mercatorY(south)) * perRadian
    val top = centerDp + (middle - mercatorY(latitudes.max())) * perRadian
    val isSeen = top >= upper && bottom <= map
    return if (isSeen) liftVertical(topDp = top, bottomDp = bottom, screen = screen) else this
}

/**
 * Widok, w którym znak [sign] pod arkuszem [screen] (szerokość [widthDp]) staje 16 dp nad arkuszem i >= 16 dp od góry.
 *
 * Wymagania: US1.5, US2.1, US16.1, US1.4, NFR-56
 */
internal fun MapCamera.revealing(sign: SignReveal?, screen: TapScreen, widthDp: Double = 0.0): MapCamera {
    val map = screen.map.value.toDouble()
    val upper = screen.top.value.toDouble()
    if (sign == null || screen.card <= 0.dp || map <= upper) return this
    val perDegree = dpPerDegree(zoom)
    val centerDp = upper + (map - upper - screen.bottom.value) / 2
    val (dx, dy) = sign.besideOffset?.takeIf { zoom >= sign.besideMinZoom } ?: (0.0 to 0.0)
    val pointX = widthDp / 2 + (sign.point.longitude - center.longitude) * perDegree + dx
    val dyLat = (mercatorY(center.latitude) - mercatorY(sign.point.latitude)) * perDegree * HALF_TURN_DEGREES / PI
    val pointY = centerDp + dyLat + dy
    val isSeen = pointY in upper..(map - screen.bottom.value) && (widthDp <= 0.0 || pointX in 0.0..widthDp)
    return if (isSeen) {
        liftVertical(topDp = pointY - sign.aboveDp, bottomDp = pointY + sign.belowDp, screen = screen)
    } else {
        this
    }
}

private fun MapCamera.liftVertical(topDp: Double, bottomDp: Double, screen: TapScreen): MapCamera {
    val covered = bottomDp - (screen.map.value.toDouble() - screen.card.value.toDouble() - REVEAL_MARGIN_DP)
    val room = (topDp - screen.top.value.toDouble() - REVEAL_MARGIN_DP).coerceAtLeast(minimumValue = 0.0)
    return if (covered > 0) shiftedNorth(-minOf(a = covered, b = room)) else this
}

/**
 * Wysokość karty zapamiętana dla czynności: pierwszy pomiar [cover] karty tej sali już z drogą ([MapPanel.wayCover]).
 * Karta bez drogi jeszcze rośnie, więc do pomiaru z drogą zostaje 0 i kamera czeka. Wymagania: US18.2, NFR-56
 */
internal fun Int.heldWith(cover: Int): Int = if (this == 0) cover else this
