/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation.sheet

import android.os.Build
import android.os.Trace
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.github.dostepnykampus.core.designsystem.Ruch
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit
import io.github.dostepnykampus.feature.map.camera.MOVE_WAIT_MILLIS
import io.github.dostepnykampus.feature.map.camera.MapMotion
import io.github.dostepnykampus.feature.map.navigation.BuildingRoute
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val SHEET_KEY = "arkusz"
private const val EXPANDED_KEY = "rozwiniety"
private const val MAP_KEY = "mapa"
private const val COVER_COUNTER = "Arkusz: zasłonięcie"

/** Znacznik testowy obrazu zamkniętej karty, która zjeżdża w dół. */
internal const val CLOSING_SHEET_TAG = "zamykana_karta"

private val MaterialStandardMediumSlide = Ruch.przesuniecie<Float>()

private val SheetStateSaver =
    Saver<SheetState, Boolean>(
        save = { it.isExpanded },
        restore = { SheetState(isExpanded = it) },
    )

/**
 * Część V1 zasłonięta przez arkusz [cover], rozwinięcie arkusza [isExpanded] dla trybu karty w nim i postój arkusza
 * rozwiniętego [isFull]. [isPending]: nowy arkusz nie ma jeszcze pomiaru, a [cover] to zasłonięcie sprzed niego.
 * [isRising]: arkusz stoi albo jedzie wyżej niż niska karta. [onExpand] od razu rozwija niski arkusz. [shownCover]
 * to zasłonięcie dołu okna w px w bieżącej klatce, także w trakcie wjazdu, gestu „Wstecz” i zjazdu arkusza;
 * czytane w fazie układu nie wywołuje ponownej kompozycji. [side] to karta V2 z boku mapy, którą V1 stawia przy
 * prawej krawędzi pod swoim nagłówkiem; `null`, gdy karty z boku nie ma.
 *
 * Wymagania: US2.8, NFR-56
 */
internal data class SheetLayout(
    val cover: Dp = 0.dp,
    val isExpanded: Boolean = false,
    val isFull: Boolean = false,
    val isPending: Boolean = false,
    val isRising: Boolean = false,
    val onExpand: () -> Unit = {},
    val shownCover: () -> Int = { 0 },
    val side: (@Composable () -> Unit)? = null,
) : PaddingValues by PaddingValues(bottom = cover)

/**
 * Część V1 zasłonięta przez arkusz V2, jako dopełnienie od dołu; bez arkusza zero. Mapa rysuje się dalej pod
 * arkuszem, a ekran V1 przesuwa o nie tylko swoje przyciski i podpis OSM, żeby stały nad arkuszem.
 * Treść arkusza dostaje tu [SheetLayout] bez dopełnienia, z rozwinięciem arkusza, z którego karta bierze tryb.
 *
 * Wymagania: NFR-37, US2.8
 */
internal val LocalSheetPadding = compositionLocalOf { SheetLayout() }

/**
 * Strategie sceny w oknie: bez arkusza w oknie, gdzie karta V2 na cały ekran zastępuje mapę.
 *
 * Wymagania: US2.9, NFR-20, NFR-51
 */
internal fun CardWindow.sceneStrategies(sheet: SheetSceneStrategy): List<SceneStrategy<NavKey>> =
    if (placement == SheetPlacement.Full) emptyList() else listOf(sheet)

/**
 * Strategia sceny dla V2: wpis z metadanymi arkusza ([metadata]) nad samym V1 rysuje się nad żywym V1 jako arkusz od
 * dołu albo, gdy okno ma miejsce ([CardWindow.placement]), jako karta w [SheetLayout.side]; V2 na pełnym ekranie omija
 * scenę ([sceneStrategies]). Mapa i karta zostają w tej samej kompozycji przy obrocie. Przewidywany gest „Wstecz”
 * przesuwa arkusz za palcem i raz zamyka V2; scena, z której NavDisplay przechodzi do innej, go nie odbiera. Zamknięty
 * arkusz wjeżdża w czasie i po krzywej ruchu mapy z [motion]. Inne układy historii zostawia scenie z jednym ekranem.
 *
 * Wymagania: NFR-15, US3, NFR-56, NFR-51
 */
internal class SheetSceneStrategy(private val motion: MapMotion) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        val base = entries.firstOrNull() ?: return null
        val isMapAlone = entries.size == 1 && MAP_KEY in base.metadata
        val isSheetOverMap = entries.size == 2 && SHEET_KEY in entries.last().metadata
        return when {
            isMapAlone -> SheetScene(map = base, sheet = null, motion = motion, onBack = onBack)
            isSheetOverMap -> SheetScene(map = base, sheet = entries.last(), motion = motion, onBack = onBack)
            else -> null
        }
    }

    /** Metadane wpisów sceny. */
    companion object {
        private val sheet: Map<String, Any> = mapOf(SHEET_KEY to true)
        private val expandedSheet: Map<String, Any> = sheet + (EXPANDED_KEY to true)
        private val map: Map<String, Any> = mapOf(MAP_KEY to true)

        /**
         * Metadane wpisu [route]: V1 to mapa, V2 arkusz nad V1, chyba że [BuildingRoute.isDirect], startujący
         * rozwinięty przy [BuildingRoute.isExpanded]; inne trasy bez.
         */
        fun metadata(route: NavKey): Map<String, Any> =
            when {
                route is MapRoute -> map
                isSheet(route) -> if ((route as BuildingRoute).isExpanded) expandedSheet else sheet
                else -> emptyMap()
            }

        /** [route] to V2 rysowane jako arkusz nad V1. */
        fun isSheet(route: NavKey): Boolean = route is BuildingRoute && !route.isDirect
    }
}

private data class SheetScene(
    val map: NavEntry<NavKey>,
    val sheet: NavEntry<NavKey>?,
    val motion: MapMotion,
    val onBack: () -> Unit,
) : Scene<NavKey> {
    override val key: Any = map.contentKey
    override val entries: List<NavEntry<NavKey>> = listOfNotNull(map, sheet)
    override val previousEntries: List<NavEntry<NavKey>> = if (sheet == null) emptyList() else listOf(map)

    private val sheetOverMap: @Composable (isSide: Boolean) -> Unit = { isSide ->
        var state by rememberSaveable(sheet != null, stateSaver = SheetStateSaver) {
            mutableStateOf(SheetState(isExpanded = sheet?.run { metadata[EXPANDED_KEY] } == true))
        }
        val shift = remember(sheet?.contentKey) { Animatable(0f) }
        var isClosing by remember(sheet?.contentKey) { mutableStateOf(false) }
        var height by remember(sheet != null) { mutableStateOf(0.dp) }
        val hidden = rememberSheetEntrance(sheet = sheet?.contentKey, motion = motion)
        val density = LocalDensity.current
        val scope = rememberCoroutineScope()
        val picture = rememberGraphicsLayer()
        val expand = remember(sheet != null) { { state = state.copy(isExpanded = true) } }
        val exit = rememberSheetExit(isShown = sheet != null)
        val isPending = sheet != null && height == 0.dp
        val cover = rememberHeldWhile(isHeld = isPending, value = if (sheet == null) 0.dp else height)
        val edge = remember { SheetEdge(exit) }
        val move = rememberPlacementMove(isSide = isSide, isShown = sheet != null)
        val isTurning = move.turns(isSide = isSide, isShown = sheet != null)
        val isMoving = sheet != null && move.isMoving(isTurning)
        val isTowardSide = if (isTurning) isSide else move.isToSide
        val sidePicture = rememberGraphicsLayer()
        val sideHidden = { if (isMoving && isTowardSide) move.entering(isTurning) else 0f }
        val bottomHidden = { if (isMoving && !isTowardSide) move.entering(isTurning) else 0f }
        SideEffect {
            if (!isSide || isTurning) move.bottomHeight = exit.height
            if (isSide) exit.keep(height = 0, offset = 1f)
            val part = { shift.value + hidden.value }
            edge.keep(cover = with(density) { cover.roundToPx() }, hidden = part.takeIf { sheet != null })
        }
        Box(modifier = Modifier.fillMaxSize()) {
            val sideCard = sheet?.takeIf { isSide }
            val isBelow = sheet != null && sideCard == null
            val silentUnderSheet = Modifier.semantics { if (isBelow) hideFromAccessibility() }
            val mapLayout =
                if (sideCard != null) {
                    SheetLayout(
                        side = {
                            MovingSideCard(move = move, picture = sidePicture, hidden = sideHidden) {
                                SideCardContent(sideCard, state.isExpanded) { state = state.copy(isExpanded = it) }
                            }
                        },
                    )
                } else {
                    SheetLayout(cover = cover, isPending = isPending, shownCover = edge::shown)
                }
            CompositionLocalProvider(LocalSheetPadding provides mapLayout) {
                Box(modifier = silentUnderSheet) { map.Content() }
            }
            if (sheet != null && isBelow) {
                val isTarget = LocalNavAnimatedContentScope.current.transition.targetState == EnterExitState.Visible
                SheetBackHandler(isEnabled = isTarget) { gesture ->
                    if (!isClosing) {
                        isClosing = state.closesOn(gesture)
                        state = state.after(gesture)
                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                            if (gesture.isSlide) {
                                shift.animateTo(state.progress, MaterialStandardMediumSlide)
                            } else {
                                shift.snapTo(state.progress)
                            }
                            if (isClosing) onBack()
                        }
                    }
                }
                Sheet(
                    isExpanded = state.isExpanded,
                    onExpandedChange = { state = state.copy(isExpanded = it) },
                    onClose = onBack,
                    onLowHeight = { height = with(density) { it.toDp() } },
                    isFullOnly = isFullOnlySheet(currentLayoutFit()),
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(constraints)
                                layout(width = placeable.width, height = placeable.height) {
                                    val part = shift.value + hidden.value + bottomHidden()
                                    val down = sheetBackOffset(part, placeable.height.toDp())
                                    exit.keep(height = placeable.height, offset = shift.value + hidden.value)
                                    placeable.place(x = 0, y = down.roundToPx())
                                }
                            }.drawWithContent {
                                val sheetContent = this
                                picture.record { sheetContent.drawContent() }
                                drawLayer(picture)
                            },
                ) { isFull, isRising ->
                    val layout =
                        SheetLayout(
                            isExpanded = state.isExpanded,
                            isFull = isFull,
                            isRising = isRising,
                            onExpand = expand,
                        )
                    CompositionLocalProvider(LocalSheetPadding provides layout) { sheet.Content() }
                }
            } else if (sheet == null && (exit.isLeaving || exit.closes(isShown = false))) {
                ClosingSheet(exit = exit, picture = picture, modifier = Modifier.align(Alignment.BottomCenter))
            }
            val leaving = { move.leaving(isTurning) }
            if (isMoving && isTowardSide) {
                val bottom = Modifier.align(Alignment.BottomCenter)
                LeavingBottomCard(move = move, picture = picture, part = leaving, modifier = bottom)
            } else if (isMoving) {
                val end = Modifier.align(Alignment.TopEnd)
                LeavingSideCard(move = move, picture = sidePicture, part = leaving, modifier = end)
            }
        }
    }

    override val content: @Composable () -> Unit = {
        sheetOverMap(sheet != null && currentCardWindow().placement == SheetPlacement.Side)
    }
}

/**
 * Karta V2 [card] rozwinięta w [SheetLayout.side] z boku mapy, z uchwytem szerokości: na całą mapę, gdy
 * [isExpanded]; zmianę szerokości zgłasza [onExpandedChange]. Wymagania: NFR-51, NFR-22, N9
 */
@Composable
internal fun SideCardContent(card: NavEntry<NavKey>, isExpanded: Boolean, onExpandedChange: (Boolean) -> Unit) {
    ResizableSideCard(isExpanded = isExpanded, onExpandedChange = onExpandedChange) {
        CompositionLocalProvider(LocalSheetPadding provides SheetLayout(isExpanded = true, isFull = true)) {
            card.Content()
        }
    }
}

/**
 * Zaznaczenie [focus] z trasy V1 do pokazania na mapie. Gdy nad V1 jest arkusz ([isSheetAbove]) bez pomiaru, mapa
 * dostaje poprzednie zaznaczenie, więc zaznaczenie i wysokość karty docierają do niej w tej samej klatce.
 *
 * Wymagania: NFR-56, US2.8
 */
@Composable
internal fun shownFocus(focus: MapFocus?, isSheetAbove: Boolean): MapFocus? {
    val sheet = LocalSheetPadding.current
    return rememberHeldWhile(isHeld = isSheetAbove && (sheet.isPending || sheet.cover == 0.dp), value = focus)
}

/** [value] albo, gdy [isHeld], wartość pokazana w poprzedniej kompozycji. */
@Composable
internal fun <T> rememberHeldWhile(isHeld: Boolean, value: T): T {
    val last = remember { HeldValue(value) }
    val shown = last.shown(isHeld = isHeld, current = value)
    SideEffect { last.keep(shown) }
    return shown
}

private class HeldValue<T>(private var last: T) {
    fun shown(isHeld: Boolean, current: T): T = if (isHeld) last else current

    fun keep(shown: T) {
        last = shown
    }
}

/**
 * Zjazd zamkniętej karty: ostatni obraz arkusza o wysokości [height] w px, schowany pod dolną krawędzią w części
 * [gone]. Karta zamknięta przez „Zamknij”, dotknięcie mapy albo „Wstecz” zjeżdża z miejsca, w którym stała, w czasie
 * `medium2`, jak przelot mapy do widoku sprzed karty; karta już schowana gestem „Wstecz” nie zjeżdża drugi raz.
 * Zjazd trwa od klatki zamknięcia ([closes], [mark]), zanim ruszy animacja. Skala animacji 0 kończy zjazd od razu.
 * Wymagania: NFR-56, US2.8
 */
internal class SheetExit {
    var height: Int = 0
        private set
    private var offset = 0f
    private var isShownBefore = false
    private var isStarting by mutableStateOf(false)
    val gone = Animatable(1f)
    val isLeaving: Boolean by derivedStateOf { isStarting || gone.value < 1f }

    /** Część wysokości karty schowana pod krawędzią w tej klatce; 1, gdy karta nie zjeżdża. */
    val hiddenPart: Float
        get() = if (isStarting) offset else gone.value

    fun keep(height: Int, offset: Float) {
        this.height = height
        this.offset = offset
    }

    /** Arkusz pokazany w poprzedniej klatce, a teraz zamknięty ([isShown] fałsz), ma z czego zjechać. */
    fun closes(isShown: Boolean): Boolean = !isShown && isShownBefore && height != 0 && offset < 1f

    /** Zapisuje po kompozycji, czy arkusz jest pokazany ([isShown]); zamknięcie zaczyna zjazd w tej samej klatce. */
    fun mark(isShown: Boolean) {
        isStarting = closes(isShown) || (isStarting && !isShown)
        isShownBefore = isShown
    }

    suspend fun leave() {
        if (!isStarting) return
        gone.snapTo(offset)
        isStarting = false
        gone.animateTo(targetValue = 1f, animationSpec = MaterialStandardMediumSlide)
    }

    suspend fun show() {
        isStarting = false
        gone.snapTo(1f)
    }
}

/**
 * Zasłonięcie dołu okna przez arkusz V2 w bieżącej klatce: najwyżej zasłonięcie otwartego arkusza, a mniej, gdy
 * arkusz jest częściowo schowany pod krawędzią przy wjeździe, geście „Wstecz” albo zjeździe po zamknięciu ([exit]).
 *
 * Wymagania: NFR-56, US2.8
 */
internal class SheetEdge(private val exit: SheetExit) {
    private var cover = 0
    private var hidden: (() -> Float)? = null

    /** Zasłonięcie otwartego arkusza [cover] w px i jego schowana część [hidden]; `null` [hidden] po zamknięciu. */
    fun keep(cover: Int, hidden: (() -> Float)?) {
        if (hidden != null) this.cover = cover
        this.hidden = hidden
    }

    /** Zasłonięty dół okna w px w tej klatce. */
    fun shown(): Int {
        val part = hidden
        val visible =
            when {
                part != null -> exit.height * (1f - part().coerceIn(minimumValue = 0f, maximumValue = 1f))
                exit.isLeaving -> exit.height * (1f - exit.hiddenPart)
                else -> 0f
            }
        return minOf(a = cover.toFloat(), b = visible).roundToInt().also(::trace)
    }

    private fun trace(shown: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && Trace.isEnabled()) {
            Trace.setCounter(COVER_COUNTER, shown.toLong())
        }
    }
}

@Composable
internal fun rememberSheetExit(isShown: Boolean): SheetExit {
    val exit = remember { SheetExit() }
    SideEffect { exit.mark(isShown) }
    LaunchedEffect(isShown) { if (isShown) exit.show() else exit.leave() }
    return exit
}

@Composable
internal fun ClosingSheet(exit: SheetExit, picture: GraphicsLayer, modifier: Modifier = Modifier) {
    val height = with(LocalDensity.current) { exit.height.toDp() }
    Box(
        modifier =
            modifier
                .offset { IntOffset(x = 0, y = (exit.hiddenPart * exit.height).roundToInt()) }
                .fillMaxWidth()
                .height(height)
                .testTag(CLOSING_SHEET_TAG)
                .semantics { hideFromAccessibility() }
                .drawWithContent { drawLayer(picture) },
    )
}

/**
 * Część wysokości arkusza [sheet] schowana pod dolną krawędzią: zamknięty arkusz zaczyna schowany i wjeżdża w czasie
 * następnego ruchu mapy z [motion], po krzywej [MapMotion.Easing]; czas ma już skalę animacji systemu. Bez ruchu mapy
 * w ciągu [MOVE_WAIT_MILLIS] wjeżdża w czasie `medium2`. Arkusz otwarty, który tylko zmienia treść, nie wjeżdża.
 *
 * Wymagania: NFR-56, US2.8
 */
@Composable
internal fun rememberSheetEntrance(sheet: Any?, motion: MapMotion): Animatable<Float, AnimationVector1D> {
    val wasShown = remember { mutableStateOf(false) }
    val hidden = remember(sheet) { Animatable(if (sheet != null && !wasShown.value) 1f else 0f) }
    val after = remember(sheet) { motion.moves }
    SideEffect { wasShown.value = sheet != null }
    LaunchedEffect(hidden) {
        if (hidden.value != 0f) {
            motion.slide(value = hidden, target = 0f, after = after, fallback = MaterialStandardMediumSlide)
        }
    }
    return hidden
}

/**
 * Przewidywany gest „Wstecz” nad arkuszem V2: gdy [isEnabled], każde zdarzenie gestu (początek, postęp, anulowanie,
 * zakończenie) trafia do [onGesture], zanim zobaczy je NavDisplay, więc scena V1 pod arkuszem zostaje bez zmian.
 */
@Composable
internal fun SheetBackHandler(isEnabled: Boolean, onGesture: (BackGesture) -> Unit) {
    val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    val currentOnGesture by rememberUpdatedState(onGesture)
    val handler =
        remember(dispatcher) {
            object : NavigationEventHandler<NavigationEventInfo.None>(NavigationEventInfo.None, isEnabled) {
                override fun onBackStarted(event: NavigationEvent) = currentOnGesture(BackGesture.Started)

                override fun onBackProgressed(event: NavigationEvent) =
                    currentOnGesture(BackGesture.Progressed(event.progress))

                override fun onBackCancelled() = currentOnGesture(BackGesture.Cancelled)

                override fun onBackCompleted() = currentOnGesture(BackGesture.Completed)
            }
        }
    SideEffect { handler.isBackEnabled = isEnabled }
    DisposableEffect(handler) {
        dispatcher.addHandler(handler)
        onDispose { handler.remove() }
    }
}
