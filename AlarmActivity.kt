package uz.dinova.app.notify

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import uz.dinova.app.core.LocalStrings
import uz.dinova.app.core.Strings
import uz.dinova.app.data.AlarmEntity
import uz.dinova.app.data.AppSettings
import uz.dinova.app.ui.DinovaBackground
import uz.dinova.app.ui.DinovaLogo
import uz.dinova.app.ui.DinovaSignatureClock
import uz.dinova.app.ui.DinovaTheme
import uz.dinova.app.ui.Dn
import uz.dinova.app.ui.GradientButton
import uz.dinova.app.ui.HudLabel
import uz.dinova.app.ui.SoftButton
import uz.dinova.app.ui.rememberClockTime

/** To'liq ekranli budilnik (qulflangan ekranda ham ko'rinadi). */
class AlarmActivity : ComponentActivity() {
    companion object {
        const val EXTRA_ALARM_ID = "alarm_id"
    }

    private var alarmId: Long = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            getSystemService(KeyguardManager::class.java)?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
        val app = container()

        setContent {
            val st by app.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            var alarm by remember { mutableStateOf<AlarmEntity?>(null) }
            LaunchedEffect(alarmId) { alarm = app.alarmRepository.get(alarmId) }
            val s = Strings.of(st.language)
            CompositionLocalProvider(LocalStrings provides s) {
                DinovaTheme(dark = true) {
                    DinovaBackground {
                        val nowState = rememberClockTime(st.zone)
                        val c = Dn.c
                        Column(
                            Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                DinovaLogo(size = 26.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(s.alarmTitle.uppercase(), style = HudLabel, color = c.accent)
                            }
                            Spacer(Modifier.height(18.dp))
                            DinovaSignatureClock(
                                nowState = nowState,
                                is24 = st.use24h,
                                dateText = { d -> s.weekdayDate(d) },
                                description = s.alarmTitle,
                                maxTileWidth = 86.dp,
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                alarm?.label?.ifBlank { null } ?: s.alarmTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = c.text,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(36.dp))
                            GradientButton(s.alarmDismiss, { dismiss() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.AlarmOff)
                            Spacer(Modifier.height(12.dp))
                            SoftButton(s.alarmSnooze, { snooze() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Snooze)
                        }
                    }
                }
            }
        }
    }

    private fun dismiss() {
        val c = container()
        c.notifier.cancelAlarm(alarmId)
        finish()
    }

    private fun snooze() {
        val c = container()
        c.notifier.cancelAlarm(alarmId)
        lifecycleScope.launch {
            c.alarmRepository.snooze(alarmId, 5)
            finish()
        }
    }
}
