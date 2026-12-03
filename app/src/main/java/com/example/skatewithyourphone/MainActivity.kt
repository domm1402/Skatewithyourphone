package com.example.skatewithyourphone

import android.app.Activity
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class MainActivity : Activity(), SensorEventListener {
    private lateinit var sensors: SensorManager
    private var rotationSensor: Sensor? = null
    private lateinit var trick: TextView
    private lateinit var scoreView: TextView
    private lateinit var hint: TextView

    private var startRoll: Float? = null
    private var startPitch: Float? = null
    private var startYaw: Float? = null
    private var score = 0
    private var lastTrickAt = 0L
    private var scoredMove = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensors = getSystemService(SENSOR_SERVICE) as SensorManager
        rotationSensor = sensors.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(0xFF101820.toInt())
        }
        fun textView(value: String, size: Float, color: Int) = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 18)
        }

        root.addView(textView("SKATE WITH YOUR PHONE", 27f, 0xFFB8F35A.toInt()))
        trick = textView("READY TO RIDE?", 30f, 0xFFFFFFFF.toInt())
        root.addView(trick)
        hint = textView(
            "Hold your phone securely in both hands. Screen facing up. Gently rotate it to play.",
            16f, 0xFFCFD8DC.toInt()
        )
        root.addView(hint)
        scoreView = textView("SCORE  0", 23f, 0xFFB8F35A.toInt())
        root.addView(scoreView)

        root.addView(Button(this).apply {
            text = "CALIBRATE START POSITION"
            setOnClickListener { calibrate() }
        })
        root.addView(Button(this).apply {
            text = "RESET SCORE"
            setOnClickListener {
                score = 0
                scoreView.text = "SCORE  0"
                trick.text = "LET'S RIDE"
            }
        })
        setContentView(root)

        if (rotationSensor == null) {
            hint.text = "This phone does not provide the motion sensor needed by this prototype."
        }
    }

    private fun calibrate() {
        startRoll = null
        startPitch = null
        startYaw = null
        scoredMove = false
        trick.text = "CALIBRATING…"
        hint.text = "Keep the phone steady in your hands for a moment."
    }

    override fun onResume() {
        super.onResume()
        rotationSensor?.let { sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    override fun onPause() {
        sensors.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_GAME_ROTATION_VECTOR) return
        val matrix = FloatArray(9)
        SensorManager.getRotationMatrixFromVector(matrix, event.values)
        val angles = FloatArray(3)
        SensorManager.getOrientation(matrix, angles)
        val yaw = Math.toDegrees(angles[0].toDouble()).toFloat()
        val pitch = Math.toDegrees(angles[1].toDouble()).toFloat()
        val roll = Math.toDegrees(angles[2].toDouble()).toFloat()

        if (startRoll == null) {
            startRoll = roll
            startPitch = pitch
            startYaw = yaw
            trick.text = "READY!"
            hint.text = "Gently rotate the phone while keeping a secure grip."
            return
        }

        val r = delta(roll, startRoll!!)
        val p = delta(pitch, startPitch!!)
        val y = delta(yaw, startYaw!!)
        val now = System.currentTimeMillis()
        if (now - lastTrickAt < 1100L) return

        val detected = when {
            abs(r) >= 125f -> if (r > 0) "KICKFLIP!" else "HEELFLIP!"
            abs(y) >= 125f -> if (y > 0) "POP SHUVIT!" else "FRONTSIDE SHUVIT!"
            abs(p) >= 125f -> "NOLLIE 180!"
            else -> null
        }

        if (detected != null && !scoredMove) {
            score += 100
            scoreView.text = "SCORE  $score"
            trick.text = detected
            hint.text = "CLEAN TRICK  +100"
            lastTrickAt = now
            scoredMove = true
            startRoll = roll
            startPitch = pitch
            startYaw = yaw
        }
        if (abs(r) < 25f && abs(p) < 25f && abs(y) < 25f) scoredMove = false
    }

    private fun delta(current: Float, origin: Float): Float {
        var value = current - origin
        while (value > 180f) value -= 360f
        while (value < -180f) value += 360f
        return value
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
