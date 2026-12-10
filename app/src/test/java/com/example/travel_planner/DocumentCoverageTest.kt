package com.example.travel_planner

import com.example.travel_planner.data.DocumentCoverageEvaluator
import com.example.travel_planner.data.TravelDocumentEntity
import com.example.travel_planner.data.TripEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentCoverageTest {

    private val today = "2026-12-10"

    private fun trip(
        id: String,
        title: String,
        start: String,
        end: String
    ) = TripEntity(
        id = id,
        userId = "user-1",
        title = title,
        location = "Test",
        startDate = start,
        endDate = end
    )

    private fun doc(
        id: Long,
        type: String,
        issueDate: String,
        expiryDate: String
    ) = TravelDocumentEntity(
        documentId = id.toString(),
        userId = "user-1",
        documentType = type,
        documentNo = "D123456$id",
        issueDate = issueDate,
        expiryDate = expiryDate
    )

    private fun visa(
        id: Long = 1L,
        issueDate: String,
        expiryDate: String
    ) = doc(id, "Visa", issueDate, expiryDate)

    @Test
    fun visaRelevantForOneTripIsValidEvenWhenAnotherTripHasNoDocument() {
        val trip1NoDoc = trip("t1", "Japan", "2026-12-15", "2026-12-20")
        val trip2Covered = trip("t2", "Korea", "2027-03-01", "2027-03-04")
        val doc = visa(issueDate = "2027-03-01", expiryDate = "2027-03-04")

        val activeTrips = DocumentCoverageEvaluator.filterActiveTrips(listOf(trip1NoDoc, trip2Covered), today)
        val coverage = doc.evaluateCoverage(activeTrips, selectedTripId = null, todayIso = today)

        assertTrue(coverage.isValid)
        assertEquals("Valid for Korea", coverage.statusText)
        assertEquals(listOf(trip2Covered), coverage.matchingTrips)

        val alert = DocumentCoverageEvaluator.buildAlert(
            documents = listOf(doc),
            activeTrips = activeTrips,
            selectedTripId = null,
            todayIso = today
        )
        assertNotNull(alert)
        assertNull(alert?.reviewDocument)
        assertEquals("Upload document", alert?.actionLabel)
        assertTrue(alert?.message?.contains("Japan") == true)
    }

    @Test
    fun filteringToCoveredTripClearsAlertBanner() {
        val trip1NoDoc = trip("t1", "Japan", "2026-12-15", "2026-12-20")
        val trip2Covered = trip("t2", "Korea", "2027-03-01", "2027-03-04")
        val doc = visa(issueDate = "2027-03-01", expiryDate = "2027-03-04")

        val activeTrips = DocumentCoverageEvaluator.filterActiveTrips(listOf(trip1NoDoc, trip2Covered), today)
        val coverage = doc.evaluateCoverage(activeTrips, selectedTripId = "t2", todayIso = today)

        assertTrue(coverage.isValid)
        assertEquals("Valid for Korea", coverage.statusText)

        val fullDocs = listOf(
            doc,
            doc(2L, "Passport", "2024-01-01", "2028-01-01"),
            doc(3L, "Insurance", "2027-02-01", "2027-03-10")
        )
        val alertWhenComplete = DocumentCoverageEvaluator.buildAlert(
            documents = fullDocs,
            activeTrips = activeTrips,
            selectedTripId = "t2",
            todayIso = today
        )
        assertNull(alertWhenComplete)
    }

    @Test
    fun completedPastTripDoesNotInvalidateUpcomingTripVisa() {
        val completedTrip = trip("t1", "Bangkok", "2026-01-10", "2026-01-15")
        val upcomingTrip = trip("t2", "Korea", "2026-12-20", "2026-12-25")
        val doc = visa(issueDate = "2026-03-01", expiryDate = "2027-03-04")

        val activeTrips = DocumentCoverageEvaluator.filterActiveTrips(listOf(completedTrip, upcomingTrip), today)
        assertEquals(listOf(upcomingTrip), activeTrips)

        val coverage = doc.evaluateCoverage(activeTrips, todayIso = today)
        val alert = DocumentCoverageEvaluator.buildAlert(listOf(doc), activeTrips, todayIso = today)

        assertTrue(coverage.isValid)
        assertEquals("Valid for Korea", coverage.statusText)
        assertNotNull(alert)
        assertEquals("Upload document", alert?.actionLabel)
        assertTrue(alert?.message?.contains("Passport") == true)
        assertTrue(alert?.message?.contains("Travel insurance") == true)
    }

    @Test
    fun expiredDocumentReportsExpiredAndReviewAction() {
        val upcomingTrip = trip("t1", "Korea", "2026-12-20", "2026-12-25")
        val expiredDoc = visa(issueDate = "2025-01-01", expiryDate = "2026-12-01")

        val activeTrips = DocumentCoverageEvaluator.filterActiveTrips(listOf(upcomingTrip), today)
        val coverage = expiredDoc.evaluateCoverage(activeTrips, todayIso = today)
        val alert = DocumentCoverageEvaluator.buildAlert(listOf(expiredDoc), activeTrips, todayIso = today)

        assertFalse(coverage.isValid)
        assertEquals("Expired", coverage.statusText)
        assertEquals(expiredDoc, alert?.reviewDocument)
        assertEquals("Review document", alert?.actionLabel)
    }

    @Test
    fun documentCoveringMultipleTripsReportsCount() {
        val trip1 = trip("t1", "Japan", "2026-12-20", "2026-12-25")
        val trip2 = trip("t2", "Korea", "2027-01-10", "2027-01-15")
        val doc = visa(issueDate = "2026-03-01", expiryDate = "2027-03-04")

        val activeTrips = DocumentCoverageEvaluator.filterActiveTrips(listOf(trip1, trip2), today)
        val coverage = doc.evaluateCoverage(activeTrips, todayIso = today)

        assertTrue(coverage.isValid)
        assertEquals("Valid for 2 trips", coverage.statusText)

        val passport = doc(2L, "Passport", "2025-01-01", "2028-01-01")
        val insurance = doc(3L, "Insurance", "2026-12-01", "2027-02-01")
        val alertWithAll = DocumentCoverageEvaluator.buildAlert(
            documents = listOf(doc, passport, insurance),
            activeTrips = activeTrips,
            todayIso = today
        )
        assertNull(alertWithAll)
    }

    @Test
    fun nonExpiredDocumentWithNoUpcomingTripsIsValid() {
        val doc = visa(issueDate = "2026-03-01", expiryDate = "2027-03-04")

        val coverage = doc.evaluateCoverage(emptyList(), todayIso = today)
        val alert = DocumentCoverageEvaluator.buildAlert(listOf(doc), emptyList(), todayIso = today)

        assertTrue(coverage.isValid)
        assertEquals("Valid", coverage.statusText)
        assertNull(alert)
    }

    @Test
    fun invalidDocumentForSingleTripTriggersReviewAlert() {
        val trip1 = trip("t1", "Japan", "2026-12-20", "2026-12-25")
        val doc = visa(issueDate = "2026-12-22", expiryDate = "2027-03-04")

        val activeTrips = DocumentCoverageEvaluator.filterActiveTrips(listOf(trip1), today)
        val coverage = doc.evaluateCoverage(activeTrips, todayIso = today)
        val alert = DocumentCoverageEvaluator.buildAlert(listOf(doc), activeTrips, todayIso = today)

        assertFalse(coverage.isValid)
        assertEquals("Not valid for trip", coverage.statusText)
        assertEquals(doc, alert?.reviewDocument)
        assertEquals("Review document", alert?.actionLabel)
    }

    @Test
    fun dashboardSummaryShowsNeutralCountWhenValidDocumentCoversOneOfTwoTrips() {
        val trip1NoDoc = trip("t1", "Johor", "2026-12-15", "2026-12-20")
        val trip2Covered = trip("t2", "Tokyo Spring", "2027-03-01", "2027-03-04")
        val validVisa = visa(issueDate = "2027-02-01", expiryDate = "2027-03-04")

        val (text, isWarning) = DocumentCoverageEvaluator.summarizeForDashboard(
            documents = listOf(validVisa),
            activeTrips = listOf(trip1NoDoc, trip2Covered),
            todayIso = today
        )

        assertEquals("1 valid document", text)
        assertFalse(isWarning)
    }

    @Test
    fun dashboardSummaryShowsAllCoveredWhenAllTripsHaveFullRequiredDocs() {
        val trip1 = trip("t1", "Johor", "2026-12-15", "2026-12-20")
        val trip2 = trip("t2", "Tokyo Spring", "2027-03-01", "2027-03-04")
        val passport = doc(1L, "Passport", "2025-01-01", "2028-01-01")
        val insurance = doc(2L, "Insurance", "2026-12-01", "2027-03-10")
        val arrivalCard = doc(3L, "Arrival Cards", "2026-12-15", "2026-12-25")
        val visa = visa(4L, issueDate = "2027-02-01", expiryDate = "2027-03-04")

        val docs = listOf(passport, insurance, arrivalCard, visa)
        val activeTrips = listOf(trip1, trip2)

        val (text, isWarning) = DocumentCoverageEvaluator.summarizeForDashboard(
            documents = docs,
            activeTrips = activeTrips,
            todayIso = today
        )
        val alert = DocumentCoverageEvaluator.buildAlert(docs, activeTrips, todayIso = today)

        assertEquals("All covered", text)
        assertFalse(isWarning)
        assertNull(alert)
    }

    @Test
    fun warningRemainsUntilInsuranceAndVisaOrArrivalCardAreUploaded() {
        val trip1 = trip("t1", "Johor", "2026-12-15", "2026-12-20")
        val trip2 = trip("t2", "Tokyo Spring", "2027-03-01", "2027-03-04")
        val passport = doc(1L, "Passport", "2025-12-01", "2027-07-31")
        val visa = visa(2L, issueDate = "2027-02-01", expiryDate = "2027-03-04")

        val activeTrips = listOf(trip1, trip2)
        val alert = DocumentCoverageEvaluator.buildAlert(
            documents = listOf(passport, visa),
            activeTrips = activeTrips,
            todayIso = today
        )

        assertNotNull(alert)
        assertEquals("Upload document", alert?.actionLabel)
        assertTrue(alert?.message?.contains("Travel insurance") == true)
        assertTrue(alert?.message?.contains("Visa or Arrival Card") == true)
    }

    @Test
    fun passportWithLessThanThreeMonthsValidityAfterTripTriggersRenewalWarning() {
        val trip1 = trip("t1", "Tokyo Spring", "2027-05-01", "2027-05-10")
        // 3 months after 2027-05-10 is 2027-08-10; passport expires 2027-07-31 (< 3 months)
        val passport = doc(1L, "Passport", "2022-05-01", "2027-07-31")
        val insurance = doc(2L, "Insurance", "2027-05-01", "2027-05-15")
        val visa = visa(3L, issueDate = "2027-04-01", expiryDate = "2027-06-01")

        val docs = listOf(passport, insurance, visa)
        val activeTrips = listOf(trip1)

        val coverage = passport.evaluateCoverage(activeTrips, todayIso = today)
        assertFalse(coverage.isValid)
        assertEquals("Needs renewal", coverage.statusText)

        val alert = DocumentCoverageEvaluator.buildAlert(docs, activeTrips, todayIso = today)
        assertNotNull(alert)
        assertEquals(passport, alert?.reviewDocument)
        assertEquals("Review document", alert?.actionLabel)
        assertTrue(alert?.message?.contains("3 months") == true)
        assertTrue(alert?.message?.contains("renew") == true)

        val (dashText, dashWarning) = DocumentCoverageEvaluator.summarizeForDashboard(
            documents = docs,
            activeTrips = activeTrips,
            todayIso = today
        )
        assertEquals("1 needs renewal", dashText)
        assertTrue(dashWarning)
    }

    @Test
    fun passportWithAtLeastThreeMonthsValidityAfterTripIsValid() {
        val trip1 = trip("t1", "Tokyo Spring", "2027-04-01", "2027-04-10")
        // 3 months after 2027-04-10 is 2027-07-10; passport expires 2027-07-31 (>= 3 months)
        val passport = doc(1L, "Passport", "2022-05-01", "2027-07-31")

        val coverage = passport.evaluateCoverage(listOf(trip1), todayIso = today)
        assertTrue(coverage.isValid)
        assertEquals("Valid for Tokyo Spring", coverage.statusText)
    }

    @Test
    fun dashboardSummaryWarnsOnlyWhenUploadedDocumentNeedsReview() {
        val trip1 = trip("t1", "Johor", "2026-12-15", "2026-12-20")
        val expiredVisa = visa(issueDate = "2025-01-01", expiryDate = "2026-12-01")

        val (text, isWarning) = DocumentCoverageEvaluator.summarizeForDashboard(
            documents = listOf(expiredVisa),
            activeTrips = listOf(trip1),
            todayIso = today
        )

        assertEquals("1 needs review", text)
        assertTrue(isWarning)
    }
}
