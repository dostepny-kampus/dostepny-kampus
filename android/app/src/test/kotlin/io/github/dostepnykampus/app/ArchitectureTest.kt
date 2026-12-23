/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoImportDeclaration
import com.lemonappdev.konsist.api.declaration.KoObjectDeclaration
import com.lemonappdev.konsist.api.declaration.KoPropertyDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/**
 * Granice warstw i modułów aplikacji sprawdzane na kodzie źródłowym.
 *
 * Wymagania: NFR-11, NFR-16
 */
class ArchitectureTest {
    private val files = Konsist.scopeFromProject().files

    private val viewModels: List<KoClassDeclaration> =
        Konsist
            .scopeFromProduction()
            .classes()
            .filter { declaration ->
                declaration.hasParentOf(ViewModel::class, AndroidViewModel::class, indirectParents = true) ||
                    declaration.name.endsWith("ViewModel")
            }

    @Test
    fun keepsCoreOffFeature() {
        files
            .filter { it.inPackage("core") }
            .assertFalse { file -> file.imports.any { it.name.startsWith("$BASE.feature.") } }
    }

    @Test
    fun keepsFeatureOffOther() {
        files
            .filter { it.inPackage("feature") }
            .assertFalse { file ->
                val own = "$BASE.feature." + file.packagePath().removePrefix("$BASE.feature.").substringBefore('.')
                file.imports.any { it.name.startsWith("$BASE.feature.") && !it.name.startsWith("$own.") }
            }
    }

    /** Kod ekranów bez sieci i bazy; testy modułu feature mogą budować repozytorium z wynikami sieci. */
    @Test
    fun keepsUiOffNetworkAndDb() {
        Konsist
            .scopeFromProduction()
            .files
            .filter { it.inPackage("feature") }
            .assertFalse { file ->
                file.imports.any { import ->
                    import.name.startsWith("$BASE.core.network.") ||
                        import.name.startsWith("$BASE.core.database.")
                }
            }
    }

    @Test
    fun keepsViewModelInFeature() {
        viewModels
            .assertFalse { !it.containingFile.inPackage("feature") }
    }

    @Test
    fun takesViewModelFromHilt() {
        viewModels
            .assertTrue(strict = true) { it.hasAnnotationWithName("HiltViewModel") }
    }

    @Test
    fun keepsRepositoryInData() {
        files
            .flatMap { it.classes() + it.interfaces() }
            .filter { it.name.endsWith("Repository") }
            .assertFalse { !it.containingFile.inPackage("core.data") }
    }

    /** Moduły funkcji biorą klienta HTTP z `core:network` przez Hilt, bez własnych importów HTTP. */
    @Test
    fun forbidsOwnHttpInFeature() {
        assertEquals(emptySet<String>(), httpFiles(featureFiles()) - OWN_HTTP.keys, HTTP_HINT)
    }

    /** wpis listy wyjątków bez importu HTTP trzeba usunąć, więc lista może tylko maleć. */
    @Test
    fun shrinksHttpList() {
        assertEquals(emptySet<String>(), OWN_HTTP.keys - httpFiles(featureFiles()))
    }

    /** pełna nazwa bez importu też wymaga biblioteki HTTP w zależnościach modułu funkcji. */
    @Test
    fun buildsWithoutHttp() {
        val allowed = OWN_HTTP.keys.map { it.removePrefix("$BASE.feature.").substringBefore('.') }.toSet()
        val modules =
            File("../feature")
                .listFiles()
                .orEmpty()
                .asSequence()
                .filter { HTTP_DEPENDENCY.containsMatchIn(File(it, "build.gradle.kts").readTextOrEmpty()) }
                .map { it.name }
                .toSet()
        assertEquals(emptySet<String>(), modules - allowed, HTTP_HINT)
    }

    /**
     * import klienta HTTP w module funkcji łamie regułę, także z gwiazdką. Konsist podaje import z gwiazdką
     * bez niej, z `isWildcard`, więc reguła dokleja ją z powrotem.
     */
    @Test
    fun rejectsOwnHttp(
        @TempDir fixtures: File,
    ) {
        val directory = File(fixtures, "map").apply { mkdirs() }
        val client = fixture(imports = "import okhttp3.OkHttpClient", body = "val c = OkHttpClient()")
        File(directory, "Tiles.kt").writeText(client)
        File(directory, "Url.kt").writeText(fixture(imports = "import java.net.*", body = "val u = URL(\"https://x\")"))
        File(directory, "Plain.kt").writeText(fixture(imports = "", body = "val a = 1"))
        val files = Konsist.scopeFromExternalDirectory(directory.absolutePath).files
        assertEquals(setOf("$BASE.feature.map.Tiles", "$BASE.feature.map.Url"), httpFiles(files))
    }

    /** Stan zmienny tylko w klasach z grafu Hilt, nie na poziomie pliku ani w `object`. */
    @Test
    fun forbidsGlobalState() {
        val production = Konsist.scopeFromProduction().files
        assertEquals(emptySet<String>(), globalState(production) - GLOBAL_STATE.keys, STATE_HINT)
        assertEquals(emptySet<String>(), GLOBAL_STATE.keys - globalState(production))
    }

    /** `var` na poziomie pliku i w `object`, `MutableStateFlow` w `companion object` łamią regułę. */
    @Test
    fun rejectsGlobalState(
        @TempDir fixtures: File,
    ) {
        val directory = File(fixtures, "state").apply { mkdirs() }
        val source =
            listOf(
                "package $BASE.feature.map",
                "import kotlinx.coroutines.flow.MutableStateFlow",
                "var agent: String? = null",
                "val fixed = 1",
                "object Cache { var last = 0\n val seen = mutableListOf<String>() }",
                "class Screen { var local = 0\n companion object { val state = MutableStateFlow(0) } }",
                "@Singleton class Store { companion object { val held = MutableStateFlow(0) } }",
            ).joinToString(separator = System.lineSeparator())
        File(directory, "State.kt").writeText(source)
        val files = Konsist.scopeFromExternalDirectory(directory.absolutePath).files
        val expected = setOf("agent", "Cache.last", "Cache.seen", "Screen.Companion.state")
        assertEquals(expected.map { "$BASE.feature.map.$it" }.toSet(), globalState(files))
    }

    /** Pliki z `@Composable` nie liczą geometrii `core.geo`; wynik przychodzi w stanie z modelu widoku. */
    @Test
    fun keepsGeometryOffComposable() {
        val found = composableGeometry(Konsist.scopeFromProduction().files)
        assertEquals(emptySet<String>(), found - GEOMETRY_OUTSIDE_VM.keys, GEOMETRY_HINT)
        assertEquals(emptySet<String>(), GEOMETRY_OUTSIDE_VM.keys - found)
    }

    /** `@Composable` z importem obliczeń geometrii łamie regułę, a model widoku nie. */
    @Test
    fun rejectsGeometryInComposable(
        @TempDir fixtures: File,
    ) {
        val directory = File(fixtures, "geo").apply { mkdirs() }
        val compute = "package $BASE.core.geo\nfun labelPoint(x: Int): Int = x"
        File(directory, "LabelPoint.kt").writeText(compute)
        val screen =
            listOf(
                "package $BASE.feature.map",
                "import $BASE.core.geo.labelPoint",
                "@Composable fun Pin() { labelPoint(1) }",
            ).joinToString(separator = System.lineSeparator())
        File(directory, "Pin.kt").writeText(screen)
        val model =
            "package $BASE.feature.map\nimport $BASE.core.geo.labelPoint\nclass PinViewModel { val p = labelPoint(1) }"
        File(directory, "PinViewModel.kt").writeText(model)
        val files = Konsist.scopeFromExternalDirectory(directory.absolutePath).files
        assertEquals(setOf("$BASE.feature.map.Pin"), composableGeometry(files))
    }

    /** Ikony ze ścieżki buduje tylko `core:designsystem` jedną wspólną funkcją. */
    @Test
    fun keepsIconsInDesignSystem() {
        val found = iconBuilders(Konsist.scopeFromProduction().files)
        assertEquals(emptySet<String>(), found - OWN_ICONS.keys, ICON_HINT)
        assertEquals(emptySet<String>(), OWN_ICONS.keys - found)
    }

    /** `ImageVector.Builder` w module funkcji łamie regułę, także pełną nazwą bez importu; sam typ nie. */
    @Test
    fun rejectsIconOutside(
        @TempDir fixtures: File,
    ) {
        val directory = File(fixtures, "icons").apply { mkdirs() }
        val vector = "androidx.compose.ui.graphics.vector"
        val samples =
            mapOf(
                "Pin" to listOf("feature.map", "import $vector.ImageVector", "val pin = ImageVector.Builder()"),
                "Nodes" to listOf("feature.map", "", "val n = $vector.addPathNodes()"),
                "Row" to listOf("feature.map", "import $vector.ImageVector", "class Row(val i: ImageVector)"),
                "Icons" to listOf("core.designsystem", "", "val n = $vector.addPathNodes()"),
            )
        samples.forEach { (name, parts) ->
            val (pack, import, body) = parts
            val source = listOf("package $BASE.$pack", import, body).joinToString(separator = System.lineSeparator())
            File(directory, "$name.kt").writeText(source)
        }
        val files = Konsist.scopeFromExternalDirectory(directory.absolutePath).files
        assertEquals(setOf("$BASE.feature.map.Pin", "$BASE.feature.map.Nodes"), iconBuilders(files))
    }

    /** Mikrofon (`AudioRecord` i `MediaRecorder`) działa wyłącznie w pakiecie `app.voice`. */
    @Test
    fun keepsAudioRecordInAppVoice() {
        val found = audioRecordFiles(Konsist.scopeFromProduction().files)
        assertEquals(emptySet<String>(), found, AUDIO_RECORD_HINT)
    }

    /** Użycie `AudioRecord` albo `MediaRecorder` poza `app.voice` łamie regułę; zapis w komentarzu KDoc nie. */
    @Test
    fun rejectsAudioRecordOutside(
        @TempDir fixtures: File,
    ) {
        val directory = File(fixtures, "mic").apply { mkdirs() }
        val samples =
            mapOf(
                "AppMic" to listOf("app.voice", "import android.media.AudioRecord", "val r = AudioRecord()"),
                "FeatureMic" to listOf("feature.voice", "import android.media.AudioRecord", "val r = AudioRecord()"),
                "DirectMic" to listOf("core.data", "", "val r = android.media.AudioRecord()"),
                "Recorder" to listOf("feature.map", "import android.media.MediaRecorder", "val r = MediaRecorder()"),
                "DocOnly" to listOf("feature.voice", "", "/** Adapter nad AudioRecord. */\ninterface Source"),
            )
        writeFixtures(directory = directory, samples = samples)
        val files = Konsist.scopeFromExternalDirectory(directory.absolutePath).files
        assertEquals(
            setOf("$BASE.feature.voice.FeatureMic", "$BASE.core.data.DirectMic", "$BASE.feature.map.Recorder"),
            audioRecordFiles(files),
            "Tylko pliki z AudioRecord albo MediaRecorder poza app.voice",
        )
    }

    /** Wysyłka nagrania audio i żądania HTTP warstwy głosu leżą wyłącznie w `core.network`. */
    @Test
    fun keepsAudioUploadInNetwork() {
        val found = audioUploadFiles(Konsist.scopeFromProduction().files)
        assertEquals(emptySet<String>(), found, AUDIO_UPLOAD_HINT)
    }

    /** Wysyłka audio albo klient HTTP w pakiecie głosu poza `core.network` łamie regułę; wpis KDoc nie. */
    @Test
    fun rejectsAudioUploadOutside(
        @TempDir fixtures: File,
    ) {
        val directory = File(fixtures, "upload").apply { mkdirs() }
        val samples =
            mapOf(
                "NetSpeech" to listOf("core.network.speech", "import okhttp3.OkHttpClient", "val t = \"audio/wav\""),
                "AppHttp" to listOf("app.voice", "import okhttp3.OkHttpClient", "val c = OkHttpClient()"),
                "DataAudio" to listOf("core.data.voice", "", "val mime = \"audio/wav\""),
                "DocRoute" to listOf("app.voice", "", "/** Wysyłka na /speech/transcriptions. */\nclass Bridge"),
            )
        writeFixtures(directory = directory, samples = samples)
        val files = Konsist.scopeFromExternalDirectory(directory.absolutePath).files
        assertEquals(
            setOf("$BASE.app.voice.AppHttp", "$BASE.core.data.voice.DataAudio"),
            audioUploadFiles(files),
            "Tylko wysyłka audio albo HTTP w pakiecie głosu poza core.network",
        )
    }

    /** Moduł `feature:voice` nie zawiera logiki NLU poza listą przejściową [LEGACY_VOICE_NLU]. */
    @Test
    fun forbidsNluInVoice() {
        val found = voiceNluFiles(Konsist.scopeFromProduction().files)
        assertEquals(emptySet<String>(), found - LEGACY_VOICE_NLU.keys, VOICE_NLU_HINT)
    }

    /** Wpis listy wyjątków NLU dla usuniętego pliku z `feature:voice` czerwieni test. */
    @Test
    fun shrinksVoiceNluList() {
        val found = voiceNluFiles(Konsist.scopeFromProduction().files)
        assertEquals(
            emptySet<String>(),
            LEGACY_VOICE_NLU.keys - found,
            "Usuń z listy wyjątków pliki NLU usunięte z feature:voice",
        )
    }

    /** Podpakiet `nlu`, klasyfikator intencji, normalizator i słownik w `feature:voice` łamią regułę. */
    @Test
    fun rejectsVoiceNlu(
        @TempDir fixtures: File,
    ) {
        val directory = File(fixtures, "nlu").apply { mkdirs() }
        val samples =
            mapOf(
                "Utterance" to listOf("feature.voice.nlu", "", "class Utterance"),
                "IntentBox" to listOf("feature.voice", "", "class IntentClassifier"),
                "Slots" to listOf("feature.voice", "", "fun parseSlots(text: String) = text"),
                "Norm" to listOf("feature.voice", "import java.text.Normalizer", "fun clean(t: String) = t"),
                "MicFlow" to listOf("feature.voice", "", "class InMemoryRecording { fun record() = Unit }"),
                "MapIntent" to listOf("feature.map", "", "class IntentMap"),
            )
        writeFixtures(directory = directory, samples = samples)
        val files = Konsist.scopeFromExternalDirectory(directory.absolutePath).files
        assertEquals(
            setOf(
                "$BASE.feature.voice.nlu.Utterance",
                "$BASE.feature.voice.IntentBox",
                "$BASE.feature.voice.Slots",
                "$BASE.feature.voice.Norm",
            ),
            voiceNluFiles(files),
            "Tylko logika NLU w feature:voice",
        )
    }

    private fun writeFixtures(directory: File, samples: Map<String, List<String>>) {
        samples.forEach { (name, parts) ->
            val (pack, import, body) = parts
            val source = listOf("package $BASE.$pack", import, body).joinToString(separator = System.lineSeparator())
            File(directory, "$name.kt").writeText(source)
        }
    }

    private fun audioRecordFiles(files: List<KoFileDeclaration>): Set<String> =
        files
            .asSequence()
            .filterNot { it.inPackage("app.voice") }
            .filter { it.usesAudioRecord() }
            .map { "${it.packagePath()}.${it.name}" }
            .toSet()

    private fun KoFileDeclaration.usesAudioRecord(): Boolean =
        imports.any { it.importsAudioRecord() } ||
            AUDIO_RECORD_CALL.containsMatchIn(codeWithoutComments(text))

    private fun KoImportDeclaration.importsAudioRecord(): Boolean {
        val full = if (isWildcard) "$name.*" else name
        return full in AUDIO_RECORD_IMPORTS
    }

    private fun audioUploadFiles(files: List<KoFileDeclaration>): Set<String> =
        files
            .asSequence()
            .filterNot { it.inPackage("core.network") }
            .filter { it.sendsAudio() }
            .map { "${it.packagePath()}.${it.name}" }
            .toSet()

    private fun KoFileDeclaration.sendsAudio(): Boolean {
        val code = codeWithoutComments(text)
        val isVoicePackage = packagePath().split('.').any { it == "voice" || it == "speech" }
        val hasHttpCall = imports.any { it.importsHttp() } || HTTP_CALL.containsMatchIn(code)
        return (isVoicePackage && hasHttpCall) || AUDIO_UPLOAD.containsMatchIn(code)
    }

    private fun voiceNluFiles(files: List<KoFileDeclaration>): Set<String> =
        files
            .asSequence()
            .filter { it.inPackage("feature.voice") }
            .filter { it.hasVoiceNlu() }
            .map { "${it.packagePath()}.${it.name}" }
            .toSet()

    private fun KoFileDeclaration.hasVoiceNlu(): Boolean =
        inPackage("feature.voice.nlu") ||
            imports.any { it.name == "java.text.Normalizer" } ||
            declarations(includeNested = true, includeLocal = false)
                .mapNotNull { (it as? KoNameProvider)?.name }
                .any { NLU_SYMBOL.matches(it) }

    private fun codeWithoutComments(source: String): String =
        COMMENT_OR_STRING.replace(source) { match ->
            if (match.value.startsWith("\"")) match.value else " "
        }

    private fun iconBuilders(files: List<KoFileDeclaration>): Set<String> =
        files
            .asSequence()
            .filterNot { it.inPackage("core.designsystem") }
            .filter { file -> ICON_CALLS.any { it in file.text } }
            .map { "${it.packagePath()}.${it.name}" }
            .toSet()

    private fun geometryImporters(files: List<KoFileDeclaration>): List<KoFileDeclaration> {
        val computations =
            files
                .filter { it.packagePath() == "$BASE.core.geo" && it.name !in GEOMETRY_CONVERSIONS }
                .flatMap { file -> file.functions(includeNested = false).map { "${file.packagePath()}.${it.name}" } }
                .toSet()
        return files
            .filter { it.inPackage("feature") || it.inPackage("app") }
            .filter { file -> file.imports.any { it.name in computations } }
    }

    private fun composableGeometry(files: List<KoFileDeclaration>): Set<String> =
        geometryImporters(files)
            .filter { file -> file.functions(includeNested = true).any { it.hasAnnotationWithName("Composable") } }
            .map { "${it.packagePath()}.${it.name}" }
            .toSet()

    private fun globalState(files: List<KoFileDeclaration>): Set<String> {
        val topLevel =
            files
                .asSequence()
                .flatMap { it.properties(includeNested = false) }
                .filter { it.isMutable() }
                .map { "${it.containingFile.packagePath()}.${it.name}" }
        val inObjects =
            files
                .asSequence()
                .flatMap { it.objects(includeNested = true) }
                .filterNot { it.isInSingleton() }
                .flatMap { owner -> owner.mutableProperties().map { "${owner.fullyQualifiedName.orEmpty()}.$it" } }
        return (topLevel + inObjects).toSet()
    }

    private fun KoObjectDeclaration.mutableProperties(): List<String> =
        properties(includeNested = false).filter { it.isMutable() }.map { it.name }

    private fun KoObjectDeclaration.isInSingleton(): Boolean =
        (containingDeclaration as? KoClassDeclaration)?.hasAnnotationWithName("Singleton") == true

    private fun KoPropertyDeclaration.isMutable(): Boolean {
        val declaration = text.substringBefore('=')
        val shape = if (':' in declaration) declaration.substringAfter(':') else text.substringAfter('=')
        return isVar || MUTABLE_TYPE.containsMatchIn(shape)
    }

    private fun fixture(imports: String, body: String): String =
        listOf("package $BASE.feature.map", imports, body).joinToString(separator = System.lineSeparator())

    private fun File.readTextOrEmpty(): String = takeIf(File::exists)?.readText().orEmpty()

    private fun featureFiles(): List<KoFileDeclaration> =
        Konsist.scopeFromProduction().files.filter { it.inPackage("feature") }

    private fun httpFiles(files: List<KoFileDeclaration>): Set<String> =
        files
            .filter { file -> file.imports.any { it.importsHttp() } }
            .map { "${it.packagePath()}.${it.name}" }
            .toSet()

    private fun KoImportDeclaration.importsHttp(): Boolean {
        val full = if (isWildcard) "$name.*" else name
        return HTTP_IMPORTS.any { full.startsWith(it) }
    }

    private fun KoFileDeclaration.packagePath(): String = packagee?.name.orEmpty()

    private fun KoFileDeclaration.inPackage(relative: String): Boolean =
        packagePath() == "$BASE.$relative" || packagePath().startsWith("$BASE.$relative.")

    private companion object {
        const val BASE = "io.github.dostepnykampus"

        const val HTTP_HINT = "Moduł funkcji buduje własnego klienta HTTP: weź klienta z core:network przez Hilt"

        val HTTP_IMPORTS = listOf("okhttp3.", "retrofit2.", "java.net.HttpURLConnection", "java.net.URL", "java.net.*")

        val HTTP_DEPENDENCY =
            Regex(
                pattern = """^\s*(implementation|api|compileOnly|runtimeOnly)\(libs\.(okhttp|retrofit)\b""",
                option = RegexOption.MULTILINE,
            )

        const val STATE_HINT =
            "Stan globalny: przenieś stan do klasy wstrzykiwanej przez Hilt i podaj go przez konstruktor"

        val MUTABLE_TYPE =
            listOf(
                "Mutable(State|Shared)Flow",
                """Atomic[A-Z]\w*""",
                "mutable(List|Map|Set)Of",
                "Mutable(List|Map|Set)",
                "ArrayList|HashMap|HashSet",
            ).joinToString(separator = "|", prefix = """\b(""", postfix = """)\b""").toRegex()

        const val GEOMETRY_HINT =
            "Geometria w pliku z @Composable: policz ją poza ekranem, poza wątkiem głównym, i podaj wynik w stanie ekranu"

        /** Zamiany modelu na typy spatialk, bez obliczeń geometrii. */
        val GEOMETRY_CONVERSIONS = setOf("SpatialkGeometry")

        /** Pliki z `@Composable` i obliczeniami `core.geo`; lista może tylko maleć. */
        val GEOMETRY_OUTSIDE_VM = emptyMap<String, String>()

        const val ICON_HINT = "Ikona budowana poza wzornictwem: dodaj ikonę w core:designsystem wspólną funkcją"

        /** Wywołania budujące ikonę; tekst pliku łapie też pełną nazwę bez importu. */
        val ICON_CALLS = listOf("ImageVector.Builder(", "addPathNodes(")

        /** Pliki budujące ikony poza `core:designsystem`; lista może tylko maleć. */
        val OWN_ICONS = emptyMap<String, String>()

        /** Stan globalny w kodzie produkcyjnym, z numerem zadania; lista może tylko maleć. */
        val GLOBAL_STATE = emptyMap<String, String>()

        /** Pliki modułów funkcji z importem HTTP, z powodem; lista może tylko maleć. */
        val OWN_HTTP = emptyMap<String, String>()

        const val AUDIO_RECORD_HINT =
            "Nagrywanie z mikrofonu poza app.voice: przenieś użycie AudioRecord i MediaRecorder do app.voice"

        val AUDIO_RECORD_IMPORTS =
            setOf(
                "android.media.AudioRecord",
                "android.media.MediaRecorder",
                "android.media.*",
            )

        val AUDIO_RECORD_CALL = Regex("""\b(AudioRecord|MediaRecorder)\b""")

        const val AUDIO_UPLOAD_HINT =
            "Wysyłka audio albo HTTP w warstwie głosu poza core.network: przenieś klienta sieciowego do core.network"

        val HTTP_CALL = Regex("""\b(OkHttpClient|HttpURLConnection)\b|\b(okhttp3|retrofit2)\.""")

        val AUDIO_UPLOAD = Regex(""""audio/[^"]*"|"WAVEfmt "|/speech/transcriptions|/voice/turns""")

        val COMMENT_OR_STRING = Regex("""("{3}[\s\S]*?"{3}|"(?:\\.|[^"\\])*"|/\*[\s\S]*?\*/|//[^\n]*)""")

        const val VOICE_NLU_HINT =
            "Logika NLU w feature:voice: rozumienie wypowiedzi, intencje i słowniki należą do serwera"

        val NLU_SYMBOL =
            Regex(
                """^(?:.*(?:Intent|Utterance|Normalizer|Extractor|Classifier|Tokenizer|Synonym|Dictionary|""" +
                    """SpeechCommand|SlotResolution|ExtractedSlots?)|""" +
                    """(?:normalize|parse|extract|classify|tokenize|recognize)""" +
                    """(?:Speech|Command|Barrier|Intent|Slot|Utterance|Entity|Building|Room|Confirmation).*)$""",
            )

        /**
         * Pliki NLU pierwszej wersji `feature:voice` do usunięcia po przejściu na dialog serwerowy;
         * lista może tylko maleć.
         */
        val LEGACY_VOICE_NLU =
            mapOf(
                "$BASE.feature.voice.BarrierGroupSpeech" to
                    "#1450: przeniesione na serwer (ADR-0018), używane jeszcze przez QuickReportDialog",
                "$BASE.feature.voice.SpeechCommand" to
                    "#1450: przeniesione na serwer (ADR-0018), używane jeszcze przez QuickReportDialog",
                "$BASE.feature.voice.SpeechTextNormalizer" to
                    "#1450: przeniesione na serwer (ADR-0018), używane jeszcze przez QuickReportMisses",
            )
    }
}
