/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

import org.gradle.api.file.Directory
import org.gradle.api.provider.ProviderFactory
import java.io.File
import java.io.StringReader
import java.util.Properties

/**
 * Parametry podpisu wydania `release` czytane ze zmiennych środowiska, właściwości Gradle albo lokalnego pliku
 * `android/keystore.properties` (poza repozytorium). Brak któregokolwiek z pól zwraca `null`, więc budowa CI bez
 * sekretów podpisu nie kończy się błędem.
 */
internal data class ReleaseSigning(
    val storeFile: File,
    val storePassword: String,
    val keyAlias: String,
    val keyPassword: String,
) {
    companion object {
        private const val PROPERTIES_FILE = "keystore.properties"

        fun resolve(providers: ProviderFactory, rootDirectory: Directory): ReleaseSigning? {
            val fileProps = loadProperties(providers, rootDirectory)
            val path = read(providers, "dk.keystorePath", "DK_KEYSTORE_PATH", fileProps, "storeFile")
            val storePassword = read(providers, "dk.keystorePassword", "DK_KEYSTORE_PASSWORD", fileProps, "storePassword")
            val keyAlias = read(providers, "dk.keyAlias", "DK_KEY_ALIAS", fileProps, "keyAlias")
            val keyPassword = read(providers, "dk.keyPassword", "DK_KEY_PASSWORD", fileProps, "keyPassword")
            if (path == null || storePassword == null || keyAlias == null || keyPassword == null) {
                return null
            }
            val rawFile = File(path)
            val resolvedFile = if (rawFile.isAbsolute) rawFile else rootDirectory.asFile.resolve(path)
            return ReleaseSigning(
                storeFile = resolvedFile,
                storePassword = storePassword,
                keyAlias = keyAlias,
                keyPassword = keyPassword,
            )
        }

        private fun loadProperties(providers: ProviderFactory, rootDirectory: Directory): Properties {
            val text = providers.fileContents(rootDirectory.file(PROPERTIES_FILE)).asText.orNull
            return Properties().apply {
                if (!text.isNullOrBlank()) {
                    load(StringReader(text))
                }
            }
        }

        private fun read(
            providers: ProviderFactory,
            gradleProperty: String,
            envVar: String,
            fileProps: Properties,
            fileKey: String,
        ): String? =
            providers.gradleProperty(gradleProperty)
                .orElse(providers.environmentVariable(envVar))
                .orNull
                ?.takeIf { it.isNotBlank() }
                ?: fileProps.getProperty(fileKey)?.takeIf { it.isNotBlank() }
    }
}
