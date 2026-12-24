package com.motionlock
import android.content.Context
import android.opengl.GLSurfaceView
import android.os.*
import android.view.MotionEvent
import java.util.Calendar
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import android.opengl.GLES30 as GL

open class SceneView(context: Context) : GLSurfaceView(context), GLSurfaceView.Renderer {
    @Volatile var config = Config()
    @Volatile var offset = 0.5f
    private val store = Store(context)
    private val power = context.getSystemService(PowerManager::class.java)
    private val ticker = Handler(Looper.getMainLooper())
    private var program = 0
    private var w = 1f; private var h = 1f
    private var last = 0L; private var time = 0f
    private val touches = FloatArray(12) { -100f }
    private var next = 0; private var lastTouch = 0L
    private var delay = 33L
    private val frame = object : Runnable {
        override fun run() { requestRender(); ticker.postDelayed(this, delay) }
    }

    init {
        setEGLContextClientVersion(3)
        preserveEGLContextOnPause = true
        setRenderer(this)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun start() {
        delay = if (power.isPowerSaveMode) 50L else if (store.smooth) 16L else 33L
        onResume(); ticker.removeCallbacks(frame); ticker.post(frame)
    }
    fun stop() { ticker.removeCallbacks(frame); onPause() }
    fun release() { stop(); super.onDetachedFromWindow() }

    private fun now() = (SystemClock.elapsedRealtime() % 1_000_000L) / 1000f
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val t = SystemClock.elapsedRealtime()
        if (t - lastTouch > 120 && width > 0) {
            lastTouch = t
            val x = e.x / width; val y = 1f - e.y / height
            queueEvent { touches[next] = x; touches[next + 1] = y; touches[next + 2] = now(); next = (next + 3) % 12 }
        }
        return true
    }

    private fun compile(type: Int, src: String) = GL.glCreateShader(type).also {
        GL.glShaderSource(it, src); GL.glCompileShader(it)
        val ok = IntArray(1); GL.glGetShaderiv(it, GL.GL_COMPILE_STATUS, ok, 0)
        check(ok[0] != 0) { GL.glGetShaderInfoLog(it) }
    }
    override fun onSurfaceCreated(gl: GL10?, c: EGLConfig?) {
        program = GL.glCreateProgram()
        GL.glAttachShader(program, compile(GL.GL_VERTEX_SHADER, VERTEX))
        GL.glAttachShader(program, compile(GL.GL_FRAGMENT_SHADER, FRAGMENT))
        GL.glLinkProgram(program)
    }
    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        w = width.toFloat(); h = height.toFloat(); GL.glViewport(0, 0, width, height)
    }
    private fun u(n: String) = GL.glGetUniformLocation(program, n)
    override fun onDrawFrame(gl: GL10?) {
        val c = config
        val t = SystemClock.elapsedRealtime()
        time = (time + (t - last).coerceAtMost(100) / 1000f * c.speed) % 1256.637f
        last = t
        val cal = Calendar.getInstance()
        val digits = intArrayOf(Calendar.HOUR_OF_DAY, Calendar.MINUTE, Calendar.DAY_OF_MONTH, Calendar.MONTH)
            .flatMap { f -> val v = cal.get(f) + if (f == Calendar.MONTH) 1 else 0; listOf(v / 10, v % 10) }
        val masks = intArrayOf(63, 6, 91, 79, 102, 109, 125, 7, 127, 111)
        GL.glUseProgram(program)
        GL.glUniform2f(u("uRes"), w, h)
        GL.glUniform1f(u("uTime"), time)
        GL.glUniform1f(u("uNow"), now())
        GL.glUniform1f(u("uHue"), c.hue)
        GL.glUniform1f(u("uBright"), c.bright)
        GL.glUniform1f(u("uPar"), offset - .5f + .08f * kotlin.math.sin(time * .2f))
        GL.glUniform1i(u("uScene"), c.scene)
        GL.glUniform1i(u("uParticles"), if (c.particles) 1 else 0)
        GL.glUniform3fv(u("uTouch"), 4, touches, 0)
        GL.glUniform1iv(u("uSeg"), 8, IntArray(8) { masks[digits[it]] }, 0)
        GL.glDrawArrays(GL.GL_TRIANGLES, 0, 3)
    }
}
