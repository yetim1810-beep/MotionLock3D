package com.motionlock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder

class MotionService : WallpaperService() {
    override fun onCreateEngine(): Engine = MotionEngine()

    inner class MotionEngine : Engine() {
        private var view: WallView? = null
        inner class WallView : SceneView(this@MotionService) {
            override fun getHolder(): SurfaceHolder = this@MotionEngine.surfaceHolder
        }
        override fun onCreate(holder: SurfaceHolder) {
            super.onCreate(holder)
            setTouchEventsEnabled(true)
            view = WallView()
        }
        override fun onVisibilityChanged(visible: Boolean) {
            val v = view ?: return
            if (visible) { v.config = Store(this@MotionService).active; v.start() } else v.stop()
        }
        override fun onTouchEvent(e: MotionEvent) {
            val v = view ?: return
            val f = surfaceHolder.surfaceFrame
            // The wallpaper view is never laid out, so give it the surface size.
            v.layout(0, 0, f.width(), f.height())
            v.onTouchEvent(e)
        }
        override fun onOffsetsChanged(x: Float, y: Float, xs: Float, ys: Float, xp: Int, yp: Int) {
            view?.offset = x
        }
        override fun onDestroy() { view?.release(); view = null; super.onDestroy() }
    }
}
