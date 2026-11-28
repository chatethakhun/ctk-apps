package cc.ctkplayground.steamtracker.ui.ebooks

import android.app.Activity

/**
 * Lets the reader run the panel at its lowest supported refresh rate while reading,
 * and raise it while the user is touching the page (zoom, pan, swipe).
 *
 * Only modes with the same resolution as the current one are considered, so the
 * display does not switch size. The system may still decline a preference.
 */
internal object ReaderRefreshRate {
    fun apply(activity: Activity, interacting: Boolean) {
        val window = activity.window
        val params = window.attributes
        val modeId = pickModeId(activity, highest = interacting)
        if (modeId != 0 && params.preferredDisplayModeId != modeId) {
            params.preferredDisplayModeId = modeId
            window.attributes = params
        }
    }

    /** Hands refresh-rate control back to the system (0 = no preference). */
    fun reset(activity: Activity) {
        val window = activity.window
        val params = window.attributes
        if (params.preferredDisplayModeId != 0) {
            params.preferredDisplayModeId = 0
            window.attributes = params
        }
    }

    @Suppress("DEPRECATION")
    private fun pickModeId(activity: Activity, highest: Boolean): Int {
        val display = activity.windowManager.defaultDisplay
        val current = display.mode
        val sameSize = display.supportedModes.filter {
            it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
        }
        val pick = if (highest) {
            sameSize.maxByOrNull { it.refreshRate }
        } else {
            sameSize.minByOrNull { it.refreshRate }
        }
        return pick?.modeId ?: 0
    }
}
