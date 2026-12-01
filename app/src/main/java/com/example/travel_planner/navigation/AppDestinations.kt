package com.example.travel_planner.navigation

sealed class AppDestination(val route: String) {
    data object Welcome : AppDestination("welcome_route")
    data object Login : AppDestination("login_route")
    data object Register : AppDestination("register_route")
    data object Dashboard : AppDestination("dashboard_route")

    // Trip routes
    data object Trip : AppDestination("trip_route")
    data object AddTrip : AppDestination("add_trip_route")
    data object EditTrip : AppDestination("edit_trip_route/{tripId}") {
        fun createRoute(tripId: String) = "edit_trip_route/$tripId"
    }

    // Expense routes
    data object Expenses : AppDestination("expenses_route")
    data object AddExpense : AppDestination("add_expense_route/{tripId}") {
        fun createRoute(tripId: String) = "add_expense_route/$tripId"
    }
    data object EditExpense : AppDestination("edit_expense_route/{expenseId}") {
        fun createRoute(expenseId: String) = "edit_expense_route/$expenseId"
    }

    // Packing routes
    data object Packing : AppDestination("packing_route")
    data object TripPackingDetail : AppDestination("trip_packing_detail_route/{tripId}") {
        fun createRoute(tripId: String) = "trip_packing_detail_route/$tripId"
    }

    data object Bookings : AppDestination("bookings_route")
    data object Activity : AppDestination("activity_route")
    data object TripItinerary : AppDestination("trip_itinerary_route/{tripId}") {
        fun createRoute(tripId: String) = "trip_itinerary_route/$tripId"
    }
    data object Documents : AppDestination("documents_route")
}
