package com.shahrour.reader

import java.lang.ref.WeakReference

/** Holds the running activity so screens can reach window-level settings (brightness, flags). */
object CurrentActivity {
    var weak: WeakReference<MainActivity>? = null
}
