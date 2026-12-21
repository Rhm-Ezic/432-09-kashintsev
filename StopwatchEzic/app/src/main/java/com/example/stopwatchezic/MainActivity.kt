package com.example.stopwatchezic

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    // IDLE   — секундомер сброшен, на кнопке "Старт".
    // RUNNING — секундомер работает, на кнопке "Пауза".
    // PAUSED — секундомер остановлен, на кнопке "Сброс".
    private enum class State {
        IDLE,
        RUNNING,
        PAUSED
    }

    companion object {
        private const val KEY_STATE = "stopwatch_state"
        private const val KEY_ACCUMULATED_MS = "accumulated_ms"
        private const val KEY_STARTED_AT_MS = "started_at_ms"
        private const val KEY_LOW_BATTERY_SHOWN = "low_battery_shown"

        // Handler используется только для обновления экрана.
        private const val UI_UPDATE_INTERVAL_MS = 30L

        // Предупреждение показывается строго при заряде ниже 15%.
        private const val LOW_BATTERY_THRESHOLD_PERCENT = 15
    }

    private lateinit var timeText: TextView
    private lateinit var actionButton: Button

    private val handler = Handler(Looper.getMainLooper())

    private var state = State.IDLE

    // Время, накопленное до текущего запуска.
    private var accumulatedMs = 0L

    // Момент последнего запуска по SystemClock.elapsedRealtime().
    private var startedAtMs = 0L

    private var batteryReceiverRegistered = false
    private var lowBatteryWarningShown = false

    // Периодически обновляет время на экране.
    private val ticker = object : Runnable {
        override fun run() {
            if (state != State.RUNNING) {
                return
            }

            timeText.text = formatTime(currentElapsedMs())
            handler.postDelayed(this, UI_UPDATE_INTERVAL_MS)
        }
    }

    // Получает сообщения об изменении состояния батареи.
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (
                intent != null &&
                intent.action == Intent.ACTION_BATTERY_CHANGED
            ) {
                handleBatteryIntent(intent)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        timeText = findViewById(R.id.timeText)
        actionButton = findViewById(R.id.actionButton)

        restoreState(savedInstanceState)

        actionButton.setOnClickListener {
            handleActionButtonClick()
        }

        renderScreen()
    }

    override fun onResume() {
        super.onResume()

        registerBatteryReceiver()

        // Заново вычисляем время после возвращения в приложение.
        renderScreen()
        startTicker()
    }

    override fun onPause() {
        // Останавливаем только обновление экрана.
        // Секундомер не останавливаем и не сбрасываем.
        stopTicker()
        unregisterBatteryReceiver()

        super.onPause()
    }

    override fun onDestroy() {
        stopTicker()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_STATE, state.ordinal)
        outState.putLong(KEY_ACCUMULATED_MS, accumulatedMs)
        outState.putLong(KEY_STARTED_AT_MS, startedAtMs)
        outState.putBoolean(
            KEY_LOW_BATTERY_SHOWN,
            lowBatteryWarningShown
        )

        super.onSaveInstanceState(outState)
    }

    private fun restoreState(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) {
            return
        }

        val savedStateOrdinal = savedInstanceState.getInt(
            KEY_STATE,
            State.IDLE.ordinal
        )

        state = State.values().getOrElse(savedStateOrdinal) {
            State.IDLE
        }

        accumulatedMs = savedInstanceState.getLong(
            KEY_ACCUMULATED_MS,
            0L
        )

        startedAtMs = savedInstanceState.getLong(
            KEY_STARTED_AT_MS,
            0L
        )

        lowBatteryWarningShown = savedInstanceState.getBoolean(
            KEY_LOW_BATTERY_SHOWN,
            false
        )
    }

    private fun handleActionButtonClick() {
        when (state) {
            State.IDLE -> startStopwatch()
            State.RUNNING -> pauseStopwatch()
            State.PAUSED -> resetStopwatch()
        }

        renderScreen()
    }

    private fun startStopwatch() {
        accumulatedMs = 0L
        startedAtMs = SystemClock.elapsedRealtime()
        state = State.RUNNING

        startTicker()
    }

    private fun pauseStopwatch() {
        // Сначала сохраняем время, пока состояние ещё RUNNING.
        accumulatedMs = currentElapsedMs()
        startedAtMs = 0L
        state = State.PAUSED

        stopTicker()
    }

    private fun resetStopwatch() {
        state = State.IDLE
        accumulatedMs = 0L
        startedAtMs = 0L

        stopTicker()
    }

    private fun startTicker() {
        handler.removeCallbacks(ticker)

        if (state == State.RUNNING) {
            handler.post(ticker)
        }
    }

    private fun stopTicker() {
        handler.removeCallbacks(ticker)
    }

    private fun currentElapsedMs(): Long {
        if (state != State.RUNNING) {
            return accumulatedMs
        }

        val currentRunMs =
            SystemClock.elapsedRealtime() - startedAtMs

        return accumulatedMs + currentRunMs.coerceAtLeast(0L)
    }

    private fun renderScreen() {
        timeText.text = formatTime(currentElapsedMs())

        val buttonTextResource = when (state) {
            State.IDLE -> R.string.start
            State.RUNNING -> R.string.pause
            State.PAUSED -> R.string.reset
        }

        actionButton.setText(buttonTextResource)
    }

    private fun formatTime(elapsedMs: Long): String {
        // Последняя группа цифр — сотые доли секунды.
        // Одна сотая доля секунды равна 10 миллисекундам.
        val totalHundredths =
            elapsedMs.coerceAtLeast(0L) / 10L

        val hundredths =
            (totalHundredths % 100L).toInt()

        val totalSeconds = totalHundredths / 100L

        val seconds =
            (totalSeconds % 60L).toInt()

        val minutes = totalSeconds / 60L

        return String.format(
            Locale.US,
            "%02d:%02d:%02d",
            minutes,
            seconds,
            hundredths
        )
    }

    private fun registerBatteryReceiver() {
        if (batteryReceiverRegistered) {
            return
        }

        val filter = IntentFilter(
            Intent.ACTION_BATTERY_CHANGED
        )

        val stickyIntent = ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        batteryReceiverRegistered = true

        /*
         * registerReceiver() возвращает последнее сохранённое системой
         * состояние батареи. Поэтому текущий заряд проверяем сразу.
         * Дальнейшие изменения придут в onReceive().
         */
        stickyIntent?.let {
            handleBatteryIntent(it)
        }
    }

    private fun unregisterBatteryReceiver() {
        if (!batteryReceiverRegistered) {
            return
        }

        unregisterReceiver(batteryReceiver)
        batteryReceiverRegistered = false
    }

    private fun handleBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(
            BatteryManager.EXTRA_LEVEL,
            -1
        )

        val scale = intent.getIntExtra(
            BatteryManager.EXTRA_SCALE,
            -1
        )

        if (level < 0 || scale <= 0) {
            return
        }

        val batteryPercent = level * 100 / scale

        if (batteryPercent < LOW_BATTERY_THRESHOLD_PERCENT) {
            // Не показываем Snackbar при каждом новом broadcast.
            if (!lowBatteryWarningShown) {
                lowBatteryWarningShown = true

                Snackbar.make(
                    findViewById<View>(R.id.rootLayout),
                    R.string.battery_low,
                    Snackbar.LENGTH_LONG
                ).show()
            }
        } else {
            // После восстановления заряда предупреждение можно
            // будет показать снова при следующем падении ниже 15%.
            lowBatteryWarningShown = false
        }
    }
}