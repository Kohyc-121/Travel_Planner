package com.example.travel_planner.navigation

sealed class AppDestination(val route: String) {
    data object Welcome : AppDestination("welcome_route")
    data object Login : AppDestination("login_route")
    data object Register : AppDestination("register_route")
    data object Dashboard : AppDestination("dashboard_route")
    data object Profile : AppDestination("profile_route")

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

    // Booking routes
    data object Bookings : AppDestination("bookings_route")
    data object TripBookings : AppDestination("trip_bookings_route/{tripId}") {
        fun createRoute(tripId: String) = "trip_bookings_route/$tripId"
    }
    data object AddBooking : AppDestination("add_booking_route/{tripId}") {
        fun createRoute(tripId: String) = "add_booking_route/$tripId"
    }
    data object EditBooking : AppDestination("edit_booking_route/{bookingId}") {
        fun createRoute(bookingId: String) = "edit_booking_route/$bookingId"
    }

    // Itinerary & Activities
    data object Activity : AppDestination("activity_route")
    data object TripItinerary : AppDestination("trip_itinerary_route/{tripId}") {
        fun createRoute(tripId: String) = "trip_itinerary_route/$tripId"
    }
    data object Documents : AppDestination("documents_route")
    data object AddDocument : AppDestination("add_document_route")
    data object EditDocument : AppDestination("edit_document_route/{documentId}") {
        fun createRoute(documentId: Long) = "edit_document_route/$documentId"
    }
}