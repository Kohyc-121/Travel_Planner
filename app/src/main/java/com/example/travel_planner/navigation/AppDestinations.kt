package com.example.travel_planner.navigation

sealed class AppDestination(val route: String) {
    data object Welcome : AppDestination("welcome_route")
    data object Login : AppDestination("login_route")
    data object Register : AppDestination("register_route")
    data object Dashboard : AppDestination("dashboard_route")

    // Six Trip Planner destinations
    data object Trip : AppDestination("trip_route")
    data object AddTrip : AppDestination("add_trip_route")
    data object EditTrip : AppDestination("edit_trip_route/{tripId}") {
        fun createRoute(tripId: String) = "edit_trip_route/$tripId"
    }

    data object Packing : AppDestination("packing_route")
    data object Expenses : AppDestination("expenses_route")
    data object Bookings : AppDestination("bookings_route")
    data object Activity : AppDestination("activity_route")
    data object Documents : AppDestination("documents_route")
}