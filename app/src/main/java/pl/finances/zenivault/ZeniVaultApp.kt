package pl.finances.zenivault

import android.app.Application
import pl.finances.zenivault.data.KeycloakClient
import pl.finances.zenivault.data.KeystoreTokenStore
import pl.finances.zenivault.data.OkHttpTransport
import pl.finances.zenivault.data.Session
import pl.finances.zenivault.data.ZeniVaultApi

class ZeniVaultApp : Application() {
    lateinit var session: Session
        private set
    lateinit var api: ZeniVaultApi
        private set

    override fun onCreate() {
        super.onCreate()
        val http = OkHttpTransport()
        val keycloak = KeycloakClient(http, BuildConfig.API_URL)
        session = Session(keycloak, KeystoreTokenStore(this))
        api = ZeniVaultApi(http, BuildConfig.API_URL, session)
    }
}
