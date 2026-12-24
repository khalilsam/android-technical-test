package fr.leboncoin.androidrecruitmenttestapp.utils

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import fr.leboncoin.androidrecruitmenttestapp.BuildConfig

/**
 * Application-scoped analytics helper.
 * Holds application [Context] (never an Activity reference) to prevent memory leaks.
 */
class AnalyticsHelper(
    private val context: Context,
) {
    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(ANALYTICS_SHARED_PREFS, Context.MODE_PRIVATE)
    }

    fun trackSelection(itemId: Int) {
        prefs.edit { putInt(SELECTED_ITEM_KEY, itemId) }
        logDebug("User selected item - $itemId")
    }

    fun trackScreenView(screenName: String) {
        logDebug("Screen viewed - $screenName")
    }

    fun trackFavoriteToggle(itemId: Int, isFavorite: Boolean) {
        logDebug("Favorite toggled - item=$itemId, isFavorite=$isFavorite")
    }

    private fun logDebug(message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message)
        }
    }

    private companion object {
        const val TAG = "AnalyticsHelper"
        const val ANALYTICS_SHARED_PREFS = "analytics_prefs"
        const val SELECTED_ITEM_KEY = "selected_item_id"
    }
}
