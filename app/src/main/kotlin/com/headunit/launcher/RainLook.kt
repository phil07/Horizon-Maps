package com.headunit.launcher

import android.opengl.GLES20
import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Rain falling over the map: many thin, faint streaks, near and far. Every drop is the same size, spread evenly through the air in front of
 * you, so how close it is decides how big it looks and how fast it passes (as in Mapbox's rain, which this began from; but the few, wide
 * drops of its example looked like solid things on an upright phone, so ours are thinner, more, and quicker). Sizes go by the height of the
 * screen. A streak has no edge: it tints the map behind it the blue of water, one side a little lighter and the other a little darker, with
 * a long faint tail, and the closer it is the more you see through it.
 *
 * The drops only lie over the map. They used to bend a copy of it, as glass does, but that broke the edges of the route line and its turn
 * arrow into teeth (the original's #807), worse on the move, where the copy was up to a tenth of a second old.
 * Light work: one set of points made once and kept on the graphics chip, moved there by the time; nothing is made per frame.
 */
internal class RainLook {
    private var prog = 0; private var tried = false; private var vbo = 0
    private var aP = 0; private var aC = 0; private var uFall = 0; private var uDown = 0; private var uSize = 0; private var uAsp = 0
    private var uCol = 0; private var uVig = 0; private var uEdge = 0; private var uLight = 0
    var note = ""; private set

    /** The drawing context has gone (or is new): everything is made again. */
    fun forget() { prog = 0; tried = false; vbo = 0 }

    /** The layer is being removed (its context is current). */
    fun free() {
        if (prog != 0) GLES20.glDeleteProgram(prog)
        if (vbo != 0) GLES20.glDeleteBuffers(1, intArrayOf(vbo), 0)
        forget()
    }

    private fun shader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, src); GLES20.glCompileShader(s)
        val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) { GLES20.glDeleteShader(s); return 0 }
        return s
    }

    private fun setUp(): Boolean {
        if (prog != 0) return true
        if (tried) return false
        tried = true
        val v = shader(GLES20.GL_VERTEX_SHADER, VS); val f = shader(GLES20.GL_FRAGMENT_SHADER, FS)
        if (v != 0 && f != 0) {
            val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f); GLES20.glLinkProgram(p)
            val ok = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0)
            if (ok[0] != 0) prog = p else GLES20.glDeleteProgram(p)
        }
        if (v != 0) GLES20.glDeleteShader(v); if (f != 0) GLES20.glDeleteShader(f)
        if (prog == 0) { note = "rain: shader failed"; return false }
        aP = GLES20.glGetAttribLocation(prog, "a_p"); aC = GLES20.glGetAttribLocation(prog, "a_c")
        uFall = GLES20.glGetUniformLocation(prog, "u_fall"); uDown = GLES20.glGetUniformLocation(prog, "u_down")
        uSize = GLES20.glGetUniformLocation(prog, "u_size"); uAsp = GLES20.glGetUniformLocation(prog, "u_asp")
        uCol = GLES20.glGetUniformLocation(prog, "u_col"); uVig = GLES20.glGetUniformLocation(prog, "u_vig"); uEdge = GLES20.glGetUniformLocation(prog, "u_edge"); uLight = GLES20.glGetUniformLocation(prog, "u_light")
        if (vbo != 0) return true
        // (six corners a drop; the first six are the whole screen, for the darker corners)
        val r = java.util.Random(7)
        val a = FloatArray((MAX + 1) * 36); var o = 0
        val corner = floatArrayOf(-1f, 0f, 1f, 0f, -1f, 1f, 1f, 0f, 1f, 1f, -1f, 1f)
        for (i in 0..MAX) {
            val x = r.nextFloat(); val y = r.nextFloat(); val z = near(r.nextFloat()); val w = if (i == 0) -1f else r.nextFloat()
            for (k in 0 until 6) { a[o] = x; a[o + 1] = y; a[o + 2] = z; a[o + 3] = w; a[o + 4] = corner[k * 2]; a[o + 5] = corner[k * 2 + 1]; o += 6 }
        }
        val b = ByteBuffer.allocateDirect(a.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(a)
        b.position(0)
        val id = IntArray(1); GLES20.glGenBuffers(1, id, 0); vbo = id[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, (MAX + 1) * 6 * 24, b, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return true
    }

    /** [tilt]: the map's, in degrees; [night]: 0 by day to 1 at night. */
    fun draw(W: Int, H: Int, tilt: Double, heavy: Boolean, night: Float, strong: Boolean) {
        if (!setUp()) return
        GLES20.glViewport(0, 0, W, H)
        GLES30.glBindVertexArray(0)
        GLES20.glDisable(GLES20.GL_STENCIL_TEST); GLES20.glDisable(GLES20.GL_SCISSOR_TEST); GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST); GLES20.glDepthMask(false)
        GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(prog)
        val asp = W.toFloat() / H
        val d = 1f - night
        // (rain falls straight down, so seen from above its lines draw together towards a point below the screen: the closer to looking
        // straight down, the nearer that point. Further off on a wide screen, or the drops at its sides would lean a lot)
        val t = Math.toRadians(tilt.coerceIn(45.0, 80.0))
        GLES20.glUniform1f(uAsp, asp)
        GLES20.glUniform1f(uDown, Math.tan(t).toFloat() * 3f * Math.max(1f, asp))
        // (half screens a second for an ordinary drop, and its half width and half length in half screens; never thinner than the screen shows)
        GLES20.glUniform1f(uFall, ((android.os.SystemClock.uptimeMillis() % 600_000L) / 1000.0 * (if (heavy) 2.1 else 1.45)).toFloat())
        GLES20.glUniform2f(uSize, Math.max(0.0027f, 1.7f / H), 0.0300f)
        // (the colour of water: a pale blue by day, a deep one at night. Mapbox's grey looked black over a green field, and a pale grey at night like snow)
        val k = ((night - 0.3f) / 0.3f).coerceIn(0f, 1f)
        fun mix(a: Float, b: Float) = a + (b - a) * k
        val o = if (heavy) 1.15f else 1f
        GLES20.glUniform4f(uCol, mix(0.62f, 0.34f), mix(0.71f, 0.46f), mix(0.83f, 0.68f), o * mix(0.36f, 0.32f))
        GLES20.glUniform1f(uEdge, mix(0.40f, 0.50f))
        GLES20.glUniform4f(uVig, 0.27f * d, 0.03f + 0.24f * d, 0.08f + 0.19f * d, if (heavy) 0.24f else 0.14f)
        // (how light the lighter side is: near white by day, only a glint at night)
        GLES20.glUniform1f(uLight, mix(1.3f, 0.5f))
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0); GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glEnableVertexAttribArray(aP); GLES20.glEnableVertexAttribArray(aC)
        GLES20.glVertexAttribPointer(aP, 4, GLES20.GL_FLOAT, false, 24, 0)
        GLES20.glVertexAttribPointer(aC, 2, GLES20.GL_FLOAT, false, 24, 16)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, (count(heavy, strong, asp) + 1) * 6)
        GLES20.glDisableVertexAttribArray(aP); GLES20.glDisableVertexAttribArray(aC)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDepthMask(true)
    }

    companion object {
        const val MAX = 2_100
        /** How many drops: more on a wider screen ([asp]: its width over its height), though an upright phone isn't left with only a few; less on a slower device. */
        fun count(heavy: Boolean, strong: Boolean, asp: Float): Int =
            (Math.sqrt(asp.toDouble()).toFloat() * (if (heavy) 1360f else 850f) * (if (strong) 1f else 0.75f)).toInt().coerceIn(40, MAX)
        /** How big a drop looks for how close it is ([r]: 0 to 1, evenly spread): 1 for the middle one. More air further off, so most are small. */
        fun near(r: Float): Float = (0.747 / Math.pow(r.toDouble().coerceAtLeast(0.03), 0.42)).toFloat()

        const val VS = """
        attribute vec4 a_p; attribute vec2 a_c;
        uniform highp float u_fall; uniform float u_down; uniform vec2 u_size; uniform float u_asp;
        varying vec3 v;
        void main() {
          if (a_p.w < 0.0) { vec2 q = vec2(a_c.x, a_c.y * 2.0 - 1.0); v = vec3(q, -1.0); gl_Position = vec4(q, 0.0, 1.0); return; }
          float big = a_p.z; float odd = fract(a_p.w * 7.31);
          // (about one in four is thicker, up to two and a half times: all as thin as each other looked like scratches)
          float fat = 1.0 + 1.5 * smoothstep(0.7, 0.95, fract(a_p.w * 13.7));
          float w = u_size.x * big * fat; float len = u_size.y * big * (0.65 + 0.8 * fract(a_p.w * 5.17));
          // falling: from just above the screen to just below it, closer ones faster, each time at another place across
          float room = 1.0 + len * 1.2;
          highp float n = a_p.y + u_fall * big * (0.6 + 0.8 * odd) / (2.0 * room);
          float y = room - fract(n) * 2.0 * room;
          // (each at its own slant, and its own length: all at the same one, they ran down the same tracks, and any behind each other joined
          // up into long lines)
          float lean = 0.12 + 0.17 * (a_p.w - 0.5);
          // (somewhere else across each time, by a step of its own)
          highp float k = mod(floor(n), 97.0);
          float x = (fract(a_p.x + k * (0.31 + 0.41 * fract(a_p.w * 23.9)) + k * k * 0.37 * fract(a_p.w * 41.3)) * 2.0 - 1.0) * (u_asp + 0.25) + lean * y;
          float c = 1.0 + y / u_down;
          vec2 s = normalize(vec2(-(lean * c + x / u_down), -1.0)); vec2 m = vec2(-s.y, s.x);
          float g = a_c.y * 2.0 - 1.0;
          vec2 p = vec2(x * c, y) + m * a_c.x * w + s * g * len;
          // (the closer, the more see-through: a big drop as strong as a small one looked like a solid thing falling)
          v = vec3(a_c.x, g, 1.0 / (0.55 + 0.45 * big));
          vec2 o = vec2(p.x / u_asp, p.y);
          gl_Position = vec4(o, 0.0, 1.0);
        }
        """
        /** A soft blue, lighter along one side and darker along the other, as light through water is: in one colour the drops were black by day and like snow at night. */
        const val FS = """
        precision mediump float;
        varying vec3 v; uniform vec4 u_col; uniform vec4 u_vig; uniform float u_edge; uniform float u_light;
        void main() {
          if (v.z < 0.0) { float o = u_vig.a * smoothstep(0.55, 1.4, length(v.xy)); gl_FragColor = vec4(u_vig.rgb * o, o); return; }
          // how thick the water is here: a soft bump across, a long faint tail behind, fullest towards the front, no edge anywhere
          float x = v.x / mix(0.55, 1.0, smoothstep(-1.0, 0.2, v.y));
          float b = max(1.0 - x * x, 0.0);
          float a = b * b * smoothstep(-1.0, 0.4, v.y) * (1.0 - smoothstep(0.5, 1.0, v.y)) * min(v.z, 1.0);
          float o = smoothstep(0.0, 0.22, a); float k = u_col.a * a; float e = u_edge * x * b * b * min(v.z, 1.0);
          gl_FragColor = vec4(u_col.rgb * (k * (1.0 + e) + u_light * max(e, 0.0)), 1.0 - (1.0 - k) * (1.0 + min(e, 0.0))) * o;
        }
        """
    }
}
