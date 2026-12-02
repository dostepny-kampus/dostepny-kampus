/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/**
 * Import funkcji albo właściwości z pakietu projektu jest używany w pliku. Użycie to wywołanie `nazwa(`, odwołanie
 * `.nazwa`, referencja `::nazwa` albo bezpośrednie odwołanie. Parametr, pole i argument nazwany o tej samej nazwie
 * użyciem nie są.
 */
class UnusedImportArchitectureTest {
    /** Import funkcji albo właściwości projektu bez użycia w pliku nie przechodzi. */
    @Test
    fun keepsOnlyUsedMemberImports() {
        assertEquals(emptyList<String>(), unusedImports(Konsist.scopeFromProject().files), HINT)
    }

    /** Import bez użycia czerwieni test, także gdy nazwa jest parametrem, polem albo argumentem nazwanym. */
    @Test
    fun rejectsUnusedMemberImport(
        @TempDir fixtures: File,
    ) {
        source(fixtures = fixtures, name = "Plain", import = "lift", code = "fun f() = 1")
        source(fixtures = fixtures, name = "Param", import = "content", code = "fun show(content: Int) = content")
        source(fixtures = fixtures, name = "Named", import = "isExpanded", code = "fun f() = g(isExpanded = true)")
        source(
            fixtures = fixtures,
            name = "Field",
            import = "place",
            code = "class C(val place: Int) { val x = place }",
        )
        source(fixtures = fixtures, name = "Call", import = "lift", code = "fun f() = lift(1)")
        source(fixtures = fixtures, name = "Member", import = "lift", code = "fun f() = x.lift")
        source(fixtures = fixtures, name = "Ref", import = "lift", code = "fun f() = ::lift")
        source(fixtures = fixtures, name = "Trailing", import = "wrap", code = "fun f() = wrap { 1 }")
        source(
            fixtures = fixtures,
            name = "Shadow",
            import = "paint",
            code = "fun g(paint: Int) = paint\n\nfun h() = paint(2)",
        )
        val files = Konsist.scopeFromExternalDirectory(fixtures.absolutePath).files
        assertEquals(
            listOf(
                "$BASE.fixture.Field → $BASE.lib.place",
                "$BASE.fixture.Named → $BASE.lib.isExpanded",
                "$BASE.fixture.Param → $BASE.lib.content",
                "$BASE.fixture.Plain → $BASE.lib.lift",
            ),
            unusedImports(files),
            "Import bez użycia w pliku",
        )
    }

    private fun source(fixtures: File, name: String, import: String, code: String) {
        File(fixtures, "$name.kt").writeText("package $BASE.fixture\n\nimport $BASE.lib.$import\n\n$code\n")
    }

    private fun unusedImports(files: List<KoFileDeclaration>): List<String> =
        files
            .flatMap { file ->
                file.imports
                    .filter { isProjectMember(it.name) && !isUsed(file, it.name.substringAfterLast('.')) }
                    .map { "${file.packagee?.name.orEmpty()}.${file.name} → ${it.name}" }
            }
            .sorted()

    private fun isProjectMember(name: String): Boolean =
        name.startsWith("$BASE.") && name.substringAfterLast('.').first().isLowerCase()

    private fun isUsed(file: KoFileDeclaration, name: String): Boolean {
        val escaped = Regex.escape(name)
        val code = file.text.lines().filterNot { it.startsWith("import ") }.joinToString("\n")
        val outside = file
            .functions(includeNested = true, includeLocal = true)
            .filter { fn -> fn.parameters.any { it.name == name } }
            .fold(code) { rest, fn -> rest.replace(fn.text, "") }
        val member = Regex("""(\.|::)$escaped(?!\w)""").containsMatchIn(code)
        val call = Regex("""(?<![\w.])$escaped\s*[({]""").containsMatchIn(outside)
        val declared = Regex("""\b(val|var)\s+$escaped\b|(?<![\w.])$escaped\s*:(?!:)""").containsMatchIn(outside)
        val reference = Regex("""(?<![\w.:])$escaped(?!\w)(?!\s*(=(?!=)|:(?!:)|->))""").containsMatchIn(outside)
        return member || call || (!declared && reference)
    }

    private companion object {
        const val BASE = "io.github.dostepnykampus"

        const val HINT = "Import funkcji albo właściwości bez użycia w pliku; usuń go"
    }
}
