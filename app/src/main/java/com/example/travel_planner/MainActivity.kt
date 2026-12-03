package com.example.travel_planner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.travel_planner.data.SupabaseProvider
import com.example.travel_planner.navigation.AppDestination
import com.example.travel_planner.ui.screens.DashboardScreen
import com.example.travel_planner.ui.screens.LoginScreen
import com.example.travel_planner.ui.screens.RegisterScreen
import com.example.travel_planner.ui.screens.WelcomeScreen
import com.example.travel_planner.ui.theme.Travel_PlannerTheme
import io.github.jan.supabase.auth.auth

import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.travel_planner.ui.screens.AddTripScreen
import com.example.travel_planner.ui.screens.EditTripScreen
import com.example.travel_planner.ui.screens.TripScreen
import com.example.travel_planner.ui.screens.AddExpenseScreen
import com.example.travel_planner.ui.screens.EditExpenseScreen
import com.example.travel_planner.ui.screens.ExpensesScreen
import com.example.travel_planner.ui.screens.PackingListScreen
import com.example.travel_planner.ui.screens.TripPackingDetailScreen
import com.example.travel_planner.ui.screens.ItineraryScreen
import com.example.travel_planner.ui.screens.ItineraryListScreen
import com.example.travel_planner.ui.screens.ProfileScreen
import com.example.travel_planner.ui.screens.BookingListScreen
import com.example.travel_planner.ui.screens.TripBookingsScreen
import com.example.travel_planner.ui.screens.AddBookingScreen
import com.example.travel_planner.ui.screens.DocumentScreen
import com.example.travel_planner.ui.screens.AddDocumentScreen
import com.example.travel_planner.ui.screens.EditDocumentScreen
import com.example.travel_planner.ui.screens.EditBookingScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Enables edge-to-edge layout so system bars integrate seamlessly
        enableEdgeToEdge()

        setContent {
            Travel_PlannerTheme {
                val navController = rememberNavController()

                // Helper lambda to navigate to Dashboard and clear auth screens from backstack
                val navigateToDashboard = {
                    navController.navigate(AppDestination.Dashboard.route) {
                        popUpTo(AppDestination.Welcome.route) { inclusive = true }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppDestination.Welcome.route
                ) {
                    // Welcome Screen
                    composable(AppDestination.Welcome.route) {
                        WelcomeScreen(
                            onNavigateToRegister = {
                                navController.navigate(AppDestination.Register.route)
                            },
                            onNavigateToLogin = {
                                navController.navigate(AppDestination.Login.route)
                            }
                        )
                    }

                    // Login Screen
                    composable(AppDestination.Login.route) {
                        LoginScreen(
                            onNavigateBackToWelcome = {
                                navController.popBackStack(AppDestination.Welcome.route, inclusive = false)
                            },
                            onNavigateToRegister = {
                                navController.navigate(AppDestination.Register.route)
                            },
                            onNavigateToDashboard = navigateToDashboard
                        )
                    }

                    // Register Screen
                    composable(AppDestination.Register.route) {
                        RegisterScreen(
                            onNavigateBackToWelcome = {
                                navController.popBackStack(AppDestination.Welcome.route, inclusive = false)
                            },
                            onNavigateToLogin = {
                                navController.navigate(AppDestination.Login.route)
                            },
                            onNavigateToDashboard = navigateToDashboard
                        )
                    }

                    // Dashboard Screen (Guarded)
                    composable(AppDestination.Dashboard.route) {
                        val isUserLoggedIn = SupabaseProvider.client.auth.currentUserOrNull() != null

                        // If not authenticated, prevent viewing dashboard and redirect to Welcome
                        if (!isUserLoggedIn) {
                            LaunchedEffect(Unit) {
                                navController.navigate(AppDestination.Welcome.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        } else {
                            DashboardScreen(
                                onSignOut = {
                                    navController.navigate(AppDestination.Welcome.route) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                },
                                onNavigateToDestination = { destination ->
                                    navController.navigate(destination.route)
                                }
                            )
                        }
                    }

                    // Planner Feature Routes (replace each placeholder with your actual screen composable)
                    composable(AppDestination.Trip.route) {
                        TripScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToAddTrip = {
                                navController.navigate(AppDestination.AddTrip.route)
                            },
                            onNavigateToEditTrip = { tripId ->
                                navController.navigate(AppDestination.EditTrip.createRoute(tripId))
                            }
                        )
                    }

                    composable(AppDestination.AddTrip.route) {
                        AddTripScreen(
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = AppDestination.EditTrip.route,
                        arguments = listOf(navArgument("tripId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
                        EditTripScreen(
                            tripId = tripId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable(AppDestination.Packing.route) {
                        PackingListScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToTripPacking = { tripId ->
                                navController.navigate(AppDestination.TripPackingDetail.createRoute(tripId))
                            }
                        )
                    }

                    composable(
                        route = AppDestination.TripPackingDetail.route,
                        arguments = listOf(navArgument("tripId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
                        TripPackingDetailScreen(
                            tripId = tripId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable(AppDestination.Expenses.route) {
                        ExpensesScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToAddExpense = { tripId ->
                                navController.navigate(AppDestination.AddExpense.createRoute(tripId))
                            },
                            onNavigateToEditExpense = { expenseId ->
                                navController.navigate(AppDestination.EditExpense.createRoute(expenseId))
                            }
                        )
                    }

                    composable(
                        route = AppDestination.AddExpense.route,
                        arguments = listOf(navArgument("tripId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
                        AddExpenseScreen(
                            tripId = tripId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = AppDestination.EditExpense.route,
                        arguments = listOf(navArgument("expenseId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val expenseId = backStackEntry.arguments?.getString("expenseId") ?: ""
                        EditExpenseScreen(
                            expenseId = expenseId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    // Booking Routes
                    composable(AppDestination.Bookings.route) {
                        BookingListScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToTripBookings = { tripId ->
                                navController.navigate(AppDestination.TripBookings.createRoute(tripId))
                            }
                        )
                    }

                    composable(
                        route = AppDestination.TripBookings.route,
                        arguments = listOf(navArgument("tripId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
                        TripBookingsScreen(
                            tripId = tripId,
                            onNavigateBack = { navController.popBackStack() },
                            onAddBookingClick = {
                                navController.navigate(AppDestination.AddBooking.createRoute(tripId))
                            },
                            onEditBookingClick = { booking ->
                                navController.navigate(AppDestination.EditBooking.createRoute(booking.bookingId))
                            }
                        )
                    }

                    composable(
                        route = AppDestination.AddBooking.route,
                        arguments = listOf(navArgument("tripId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
                        AddBookingScreen(
                            tripId = tripId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = AppDestination.EditBooking.route,
                        arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val bookingId = backStackEntry.arguments?.getString("bookingId") ?: ""
                        EditBookingScreen(
                            bookingId = bookingId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = AppDestination.TripItinerary.route,
                        arguments = listOf(navArgument("tripId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val tripId = backStackEntry.arguments?.getString("tripId") ?: ""
                        ItineraryScreen(
                            tripId = tripId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable(AppDestination.Activity.route) {
                        ItineraryListScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToTripItinerary = { tripId ->
                                navController.navigate(AppDestination.TripItinerary.createRoute(tripId))
                            }
                        )
                    }
                    composable(AppDestination.Documents.route) {
                        DocumentScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onAddDocumentClick = {
                                navController.navigate(AppDestination.AddDocument.route)
                            },
                            onEditDocumentClick = { doc ->
                                navController.navigate(AppDestination.EditDocument.createRoute(doc.documentId))
                            }
                        )
                    }

                    composable(AppDestination.AddDocument.route) {
                        AddDocumentScreen(
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = AppDestination.EditDocument.route,
                        arguments = listOf(navArgument("documentId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val documentId = backStackEntry.arguments?.getLong("documentId") ?: 0L
                        EditDocumentScreen(
                            documentId = documentId,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppDestination.Profile.route) {
                        ProfileScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onSignOut = {
                                navController.navigate(AppDestination.Welcome.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlannerPlaceholderScreen(
    title: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "$title Screen",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onBack) {
            Text("Back to Dashboard")
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    Travel_PlannerTheme {
        Greeting("Android")
    }
}