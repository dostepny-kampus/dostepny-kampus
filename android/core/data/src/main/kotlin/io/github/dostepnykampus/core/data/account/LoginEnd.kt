/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

package io.github.dostepnykampus.core.data.account

import android.net.Uri
import androidx.core.net.toUri
import io.github.dostepnykampus.core.data.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.openid.appauth.AuthState
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton

internal fun interface LoginEnd {
    /** Kończy sesję [login] w Usłudze logowania. Nie rzuca wyjątku, gdy usługa jest nieosiągalna. */
    suspend fun end(login: AuthState)
}

/**
 * Kończy sesję w Usłudze logowania kanałem zwrotnym: wysyła token odświeżania do punktu `logout` realmu [realm].
 * Logowanie bez tokenu odświeżania pomija.
 */
@Singleton
internal class RealmLoginEnd(
    private val realm: Uri,
) : LoginEnd {
    @Inject
    constructor() : this(BuildConfig.LOGIN_REALM_URL.toUri())

    override suspend fun end(login: AuthState) {
        val token = login.refreshToken ?: return
        val form = "client_id=$LOGIN_CLIENT_ID&refresh_token=${Uri.encode(token)}"
        val address = realm.buildUpon().appendEncodedPath("protocol/openid-connect/logout").build()
        withContext(Dispatchers.IO) {
            try {
                val connection = URI(address.toString()).toURL().openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                connection.outputStream.use { it.write(form.toByteArray()) }
                connection.responseCode
                connection.disconnect()
            } catch (_: IOException) {
                return@withContext
            }
        }
    }
}
