/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import androidx.core.content.FileProvider
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.nio.file.Path

/**
 * Zastępuje porównanie katalogu w `FileProvider`, które zakłada separator Androida, a Robolectric używa ścieżek
 * systemu hosta. Wymaga `instrumentedPackages = ["androidx.core.content"]` w `@Config` testu.
 */
@Implements(className = "androidx.core.content.FileProvider\$SimplePathStrategy", isInAndroidSdk = false)
class FileProviderPathShadow {
    /** Czy [filePath] leży w katalogu [rootPath], liczonym według ścieżek systemu hosta. */
    @Implementation
    fun belongsToRoot(filePath: String, rootPath: String): Boolean =
        Path.of(filePath).let { it != Path.of(rootPath) && it.startsWith(Path.of(rootPath)) }
}

/** `FileProvider` trzyma katalogi pierwszej aktywności w statycznej pamięci, a każdy test ma nowy katalog plików. */
fun forgetFileProviderRoots() {
    val cache = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }
    (cache.get(null) as MutableMap<*, *>).clear()
}
