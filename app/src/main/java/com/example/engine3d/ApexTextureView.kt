package com.example.engine3d

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Choreographer
import android.view.TextureView
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface

/**
 * TextureView-backed OpenGL ES 2.0 host synchronized with display vsync via Choreographer.
 * Avoids Android SurfaceView/SurfaceSyncGroup transaction timeouts inside Jetpack Compose
 * and prevents BufferQueue/FrameEvents mismatches from unpaced or post-destroy swaps.
 */
class ApexTextureView(
    context: Context,
    private val renderer: ApexRenderer
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var renderThread: GlRenderThread? = null
    @Volatile private var hostPaused = false

    init {
        isOpaque = true
        surfaceTextureListener = this
    }

    fun onResume() {
        hostPaused = false
        renderThread?.setPaused(false)
    }

    fun onPause() {
        hostPaused = true
        renderThread?.setPaused(true)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        stopRenderThread()
        if (width > 0 && height > 0) {
            surface.setDefaultBufferSize(width, height)
        }
        val thread = GlRenderThread(surface, width, height, renderer, hostPaused)
        renderThread = thread
        thread.start()
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        if (width > 0 && height > 0) {
            surface.setDefaultBufferSize(width, height)
        }
        renderThread?.onResize(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        stopRenderThread()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onDetachedFromWindow() {
        stopRenderThread()
        super.onDetachedFromWindow()
    }

    private fun stopRenderThread() {
        val thread = renderThread ?: return
        renderThread = null
        thread.requestExit()
        try {
            thread.join(2000L)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private class GlRenderThread(
        private val surfaceTexture: SurfaceTexture,
        initialWidth: Int,
        initialHeight: Int,
        private val renderer: ApexRenderer,
        initialPaused: Boolean
    ) : Thread("Apex3DRenderer") {

        private val lock = Object()
        private val swapLock = Object()
        private val mainHandler = Handler(Looper.getMainLooper())

        @Volatile private var running = true
        @Volatile private var paused = initialPaused
        @Volatile private var surfaceDestroyed = false
        @Volatile private var width = initialWidth
        @Volatile private var height = initialHeight
        @Volatile private var sizeChanged = true
        @Volatile private var frameRequested = !initialPaused
        @Volatile private var callbackScheduled = false

        private val frameCallback = Choreographer.FrameCallback {
            synchronized(lock) {
                callbackScheduled = false
                if (!running || paused || surfaceDestroyed) return@FrameCallback
                frameRequested = true
                lock.notifyAll()
            }
        }

        private fun scheduleNextFrame() {
            synchronized(lock) {
                if (!running || paused || surfaceDestroyed || callbackScheduled) return
                callbackScheduled = true
            }
            mainHandler.post {
                val shouldPost = synchronized(lock) {
                    if (!running || paused || surfaceDestroyed) {
                        callbackScheduled = false
                        false
                    } else {
                        true
                    }
                }
                if (shouldPost) {
                    Choreographer.getInstance().postFrameCallback(frameCallback)
                }
            }
        }

        private fun cancelScheduledFrame() {
            synchronized(lock) {
                callbackScheduled = false
            }
            if (Looper.myLooper() == Looper.getMainLooper()) {
                Choreographer.getInstance().removeFrameCallback(frameCallback)
            } else {
                mainHandler.post {
                    Choreographer.getInstance().removeFrameCallback(frameCallback)
                }
            }
        }

        fun setPaused(value: Boolean) {
            synchronized(lock) {
                paused = value
                if (value) {
                    frameRequested = false
                } else if (running && !surfaceDestroyed) {
                    frameRequested = true
                }
                lock.notifyAll()
            }
            if (value) {
                cancelScheduledFrame()
            }
        }

        fun onResize(newWidth: Int, newHeight: Int) {
            synchronized(lock) {
                width = newWidth
                height = newHeight
                sizeChanged = true
                if (!paused && !surfaceDestroyed) {
                    frameRequested = true
                }
                lock.notifyAll()
            }
        }

        fun requestExit() {
            synchronized(lock) {
                running = false
                surfaceDestroyed = true
                frameRequested = false
                lock.notifyAll()
            }
            cancelScheduledFrame()
            // Wait for any in-flight eglSwapBuffers call to finish before SurfaceTexture is released.
            synchronized(swapLock) {
                // Barrier only
            }
        }

        private fun isSurfaceTextureReleased(): Boolean {
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && surfaceTexture.isReleased
        }

        override fun run() {
            val egl = EGLContext.getEGL() as EGL10
            val display: EGLDisplay = egl.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
            if (display == EGL10.EGL_NO_DISPLAY) {
                Log.e("ApexTextureView", "EGL_NO_DISPLAY")
                return
            }

            val version = IntArray(2)
            if (!egl.eglInitialize(display, version)) {
                Log.e("ApexTextureView", "eglInitialize failed")
                return
            }

            val attribList = intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT,
                EGL10.EGL_RED_SIZE, 8,
                EGL10.EGL_GREEN_SIZE, 8,
                EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_ALPHA_SIZE, 0,
                EGL10.EGL_DEPTH_SIZE, 16,
                EGL10.EGL_STENCIL_SIZE, 0,
                EGL10.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfig = IntArray(1)
            if (!egl.eglChooseConfig(display, attribList, configs, 1, numConfig) || numConfig[0] == null) {
                Log.e("ApexTextureView", "eglChooseConfig failed")
                egl.eglTerminate(display)
                return
            }
            val config = configs[0]!!

            val contextAttribs = intArrayOf(EGL_CONTEXT_CLIENT_VERSION, 2, EGL10.EGL_NONE)
            val context: EGLContext = egl.eglCreateContext(display, config, EGL10.EGL_NO_CONTEXT, contextAttribs)
            if (context == EGL10.EGL_NO_CONTEXT) {
                Log.e("ApexTextureView", "Failed to create EGL context")
                egl.eglTerminate(display)
                return
            }

            // Wait for valid non-zero surface dimensions before creating the window surface.
            var initW: Int
            var initH: Int
            synchronized(lock) {
                while (running && !surfaceDestroyed && (width <= 0 || height <= 0)) {
                    try {
                        lock.wait(100)
                    } catch (_: InterruptedException) {
                        egl.eglDestroyContext(display, context)
                        egl.eglTerminate(display)
                        return
                    }
                }
                if (!running || surfaceDestroyed || isSurfaceTextureReleased()) {
                    egl.eglDestroyContext(display, context)
                    egl.eglTerminate(display)
                    return
                }
                initW = width
                initH = height
                sizeChanged = false
            }

            val surface: EGLSurface = synchronized(swapLock) {
                if (!running || surfaceDestroyed || isSurfaceTextureReleased()) {
                    EGL10.EGL_NO_SURFACE
                } else {
                    egl.eglCreateWindowSurface(display, config, surfaceTexture, null)
                }
            }

            if (surface == EGL10.EGL_NO_SURFACE) {
                Log.e("ApexTextureView", "Failed to create EGL surface")
                egl.eglDestroyContext(display, context)
                egl.eglTerminate(display)
                return
            }

            if (!egl.eglMakeCurrent(display, surface, surface, context)) {
                Log.e("ApexTextureView", "eglMakeCurrent failed")
                egl.eglDestroySurface(display, surface)
                egl.eglDestroyContext(display, context)
                egl.eglTerminate(display)
                return
            }

            // Request vsync-locked swaps when supported by the EGL driver.
            val currentEglDisplay = EGL14.eglGetCurrentDisplay()
            if (currentEglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglSwapInterval(currentEglDisplay, 1)
            }

            var lastSwapNs = 0L

            try {
                renderer.onSurfaceCreated(null, config)
                renderer.onSurfaceChanged(null, initW, initH)

                while (true) {
                    var shouldResize = false
                    var w = 0
                    var h = 0

                    synchronized(lock) {
                        while (running && !surfaceDestroyed && (paused || !frameRequested || width <= 0 || height <= 0)) {
                            try {
                                lock.wait(250)
                            } catch (_: InterruptedException) {
                                return
                            }
                        }
                        if (!running || surfaceDestroyed) break
                        frameRequested = false
                        if (sizeChanged) {
                            shouldResize = true
                            w = width
                            h = height
                            sizeChanged = false
                        }
                    }

                    // Pace against minimum frame interval even if driver/Choreographer bursts.
                    val nowNs = System.nanoTime()
                    val elapsedNs = nowNs - lastSwapNs
                    if (lastSwapNs != 0L && elapsedNs in 0 until MIN_FRAME_NS) {
                        val sleepMs = (MIN_FRAME_NS - elapsedNs) / 1_000_000L
                        if (sleepMs > 0L) {
                            try {
                                sleep(sleepMs)
                            } catch (_: InterruptedException) {
                                break
                            }
                        }
                    }

                    if (!running || paused || surfaceDestroyed) {
                        continue
                    }

                    if (shouldResize && w > 0 && h > 0) {
                        renderer.onSurfaceChanged(null, w, h)
                    }

                    renderer.onDrawFrame(null)

                    val swapped = synchronized(swapLock) {
                        if (!running || paused || surfaceDestroyed || isSurfaceTextureReleased()) {
                            return@synchronized false
                        }
                        val ok = egl.eglSwapBuffers(display, surface)
                        if (!ok) {
                            val err = egl.eglGetError()
                            if (err != EGL10.EGL_BAD_SURFACE && err != EGL10.EGL_BAD_NATIVE_WINDOW) {
                                Log.w("ApexTextureView", "eglSwapBuffers failed: 0x${err.toString(16)}")
                            }
                        }
                        ok
                    }

                    lastSwapNs = System.nanoTime()

                    if (!swapped) {
                        if (!running || surfaceDestroyed || isSurfaceTextureReleased()) break
                        if (paused) continue
                        break
                    }

                    scheduleNextFrame()
                }
            } finally {
                cancelScheduledFrame()
                synchronized(swapLock) {
                    egl.eglMakeCurrent(display, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_CONTEXT)
                    egl.eglDestroySurface(display, surface)
                    egl.eglDestroyContext(display, context)
                    egl.eglTerminate(display)
                }
            }
        }

        companion object {
            private const val EGL_CONTEXT_CLIENT_VERSION = 0x3098
            private const val EGL_OPENGL_ES2_BIT = 4
            private const val MIN_FRAME_NS = 15_000_000L
        }
    }
}
