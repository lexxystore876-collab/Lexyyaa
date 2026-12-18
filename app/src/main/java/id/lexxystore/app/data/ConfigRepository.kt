package id.lexxystore.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.lexxyStore by preferencesDataStore(name = "lexxy_config")

class ConfigRepository(private val ctx: Context) {

    private object K {
        val rounds = intPreferencesKey("rounds")
        val myPlus = intPreferencesKey("my_plus_clicks")
        val repeat = intPreferencesKey("repeat_count")
        val delay = longPreferencesKey("normal_delay_ms")
        val interval = longPreferencesKey("my_plus_interval_ms")
        val timeout = longPreferencesKey("search_timeout_ms")
        val confidence = floatPreferencesKey("confidence")
        val manualX = intPreferencesKey("manual_x")
        val manualY = intPreferencesKey("manual_y")
        val theme = stringPreferencesKey("theme")
        val verify = booleanPreferencesKey("verify_click")
        val pkg = stringPreferencesKey("game_package")
    }

    suspend fun read(): MatchConfig {
        val p = ctx.lexxyStore.data.first()
        val d = MatchConfig()
        return MatchConfig(
            rounds = p[K.rounds] ?: d.rounds,
            myPlusClicks = p[K.myPlus] ?: d.myPlusClicks,
            repeatCount = p[K.repeat] ?: d.repeatCount,
            normalDelayMs = p[K.delay] ?: d.normalDelayMs,
            myPlusIntervalMs = p[K.interval] ?: d.myPlusIntervalMs,
            searchTimeoutMs = p[K.timeout] ?: d.searchTimeoutMs,
            confidence = p[K.confidence] ?: d.confidence,
            manualX = p[K.manualX] ?: d.manualX,
            manualY = p[K.manualY] ?: d.manualY,
            theme = p[K.theme] ?: d.theme,
            verifyClick = p[K.verify] ?: d.verifyClick,
            gamePackage = p[K.pkg] ?: d.gamePackage
        )
    }

    suspend fun write(c: MatchConfig) {
        ctx.lexxyStore.edit { p ->
            p[K.rounds] = c.rounds
            p[K.myPlus] = c.myPlusClicks
            p[K.repeat] = c.repeatCount
            p[K.delay] = c.normalDelayMs
            p[K.interval] = c.myPlusIntervalMs
            p[K.timeout] = c.searchTimeoutMs
            p[K.confidence] = c.confidence
            p[K.manualX] = c.manualX
            p[K.manualY] = c.manualY
            p[K.theme] = c.theme
            p[K.verify] = c.verifyClick
            p[K.pkg] = c.gamePackage
        }
    }
}
