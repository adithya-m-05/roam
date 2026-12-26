package com.app.roam.navigation

import android.net.Uri

sealed class RoamDestination(val route: String) {
    data object Home : RoamDestination("home")
    data object Map : RoamDestination("map?focusId={focusId}") {
        fun createRoute(focusJourneyId: String? = null): String {
            return if (focusJourneyId != null) {
                "map?focusId=${Uri.encode(focusJourneyId)}"
            } else {
                "map"
            }
        }
    }
    data object Collections : RoamDestination("collections")
    data object Settings : RoamDestination("settings")
    data object JourneyDetail : RoamDestination("journey/{journeyId}") {
        fun createRoute(journeyId: String): String = "journey/${Uri.encode(journeyId)}"
    }
}
