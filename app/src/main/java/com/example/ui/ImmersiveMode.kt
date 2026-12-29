package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Shared Android immersive full-screen helper.
 *
 * - Draws edge-to-edge including behind camera cutouts (always / shortEdges).
 * - Hides both status bar and navigation bar with transient swipe-to-reveal.
 * - Re-hides system bars whenever the keyboard closes or a window regains focus.
 */
object ImmersiveMode {

  fun applyToWindow(window: Window) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      window.attributes = window.attributes.apply {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
      }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      window.attributes = window.attributes.apply {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
      }
    }
    hideSystemBars(window)
  }

  fun hideSystemBars(window: Window) {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
      WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
  }

  /**
   * Watches IME visibility on [decorView] and re-hides system bars the moment
   * the software keyboard closes. Returns a detach lambda for cleanup.
   */
  fun attachKeyboardRehideListener(window: Window): () -> Unit {
    val decorView = window.decorView
    var wasImeVisible = ViewCompat.getRootWindowInsets(decorView)
      ?.isVisible(WindowInsetsCompat.Type.ime()) == true
    var pendingRehide: Runnable? = null

    val listener = androidx.core.view.OnApplyWindowInsetsListener { view, insets ->
      val imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
      val barsVisible = insets.isVisible(WindowInsetsCompat.Type.statusBars()) ||
        insets.isVisible(WindowInsetsCompat.Type.navigationBars())
      if (wasImeVisible && !imeVisible) {
        pendingRehide?.let { view.removeCallbacks(it) }
        val r = Runnable { hideSystemBars(window) }
        pendingRehide = r
        view.post(r)
      } else if (!imeVisible && barsVisible && view.hasWindowFocus()) {
        pendingRehide?.let { view.removeCallbacks(it) }
        val r = Runnable {
          val current = ViewCompat.getRootWindowInsets(view)
          val stillNoIme = current?.isVisible(WindowInsetsCompat.Type.ime()) != true
          if (stillNoIme && view.hasWindowFocus()) {
            hideSystemBars(window)
          }
        }
        pendingRehide = r
        // Allow transient swipe-to-reveal briefly, then re-hide automatically
        view.postDelayed(r, 2500L)
      }
      wasImeVisible = imeVisible
      ViewCompat.onApplyWindowInsets(view, insets)
    }
    ViewCompat.setOnApplyWindowInsetsListener(decorView, listener)
    return {
      pendingRehide?.let { decorView.removeCallbacks(it) }
      pendingRehide = null
      ViewCompat.setOnApplyWindowInsetsListener(decorView, null)
    }
  }

  fun findActivity(context: Context): Activity? {
    var ctx: Context? = context
    while (ctx is ContextWrapper) {
      if (ctx is Activity) return ctx
      ctx = ctx.baseContext
    }
    return null
  }
}

/**
 * Call inside any Compose [androidx.compose.ui.window.Dialog] or
 * [androidx.compose.material3.AlertDialog] content block so the dialog's own
 * Window stays in immersive mode and re-hides bars when its keyboard closes.
 */
@Composable
fun KeepDialogImmersive() {
  val view = LocalView.current
  val dialogWindow = (view.parent as? DialogWindowProvider)?.window

  SideEffect {
    dialogWindow?.let { ImmersiveMode.applyToWindow(it) }
  }

  DisposableEffect(dialogWindow, view) {
    val window = dialogWindow ?: return@DisposableEffect onDispose {}
    val detachIme = ImmersiveMode.attachKeyboardRehideListener(window)

    val focusListener = android.view.ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
      if (hasFocus) ImmersiveMode.hideSystemBars(window)
    }
    val observer = window.decorView.viewTreeObserver
    observer.addOnWindowFocusChangeListener(focusListener)

    onDispose {
      detachIme()
      if (window.decorView.viewTreeObserver.isAlive) {
        window.decorView.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
      }
      // Re-assert immersive mode on the host Activity window when dialog closes
      ImmersiveMode.findActivity(view.context)?.window?.let { hostWindow ->
        hostWindow.decorView.post { ImmersiveMode.hideSystemBars(hostWindow) }
      }
    }
  }
}
