package com.indiehost.launcher

/** Reduced-motion rule, with the Android read isolated in `MainActivity`. */
object Motion {

    /** Android's animator duration scale is 0 when the user asked for no motion. */
    fun enabled(scale: Float): Boolean = scale > 0f
}
