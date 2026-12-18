package com.vinodsakala.firebaseagent

import app.cash.turbine.test
import com.vinodsakala.firebaseagent.data.repository.FirebaseAIRepository
import com.vinodsakala.firebaseagent.domain.model.DayPlan
import com.vinodsakala.firebaseagent.domain.model.HolidayItinerary
import com.vinodsakala.firebaseagent.presentation.dashboard.DashboardIntent
import com.vinodsakala.firebaseagent.presentation.dashboard.DashboardViewModel
import com.vinodsakala.firebaseagent.presentation.travel.TravelAdvisorViewModel
import com.vinodsakala.firebaseagent.presentation.travel.TravelIntent
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NexusAIMviTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FirebaseAIRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `dashboard voice-to-text result triggers streaming LLM response and adds badge`() = runTest {
        every { repository.streamTextChat("Best beaches in Goa") } returns flowOf("Palolem ", "and Agonda.")
        val viewModel = DashboardViewModel(repository)

        viewModel.onIntent(DashboardIntent.VoiceResultConfirmed("Best beaches in Goa"))
        advanceUntilIdle()

        val messages = viewModel.state.value.messages
        val userMessage = messages[messages.size - 2]
        val botMessage = messages.last()

        assertEquals("Best beaches in Goa", userMessage.text)
        assertEquals("Voice-to-Text Search", userMessage.audioTranscriptBadge)
        assertEquals("Palolem and Agonda.", botMessage.text)
        assertFalse(botMessage.isStreaming)
    }

    @Test
    fun `travel advisor calculates duration and generates itinerary for adults and children`() = runTest {
        val mockItinerary = HolidayItinerary(
            destination = "Munnar",
            summary = "Family hill-station getaway",
            estimatedBudgetINR = 850,
            days = listOf(
                DayPlan(
                    dayNumber = 1,
                    title = "Tea Gardens",
                    kidFriendlyNote = "Toy train ride"
                )
            )
        )
        coEvery {
            repository.generateHolidayPlan(
                destination = "Munnar",
                fromDate = any(),
                toDate = any(),
                adults = 2,
                children = 1,
                preferences = any()
            )
        } returns mockItinerary

        val viewModel = TravelAdvisorViewModel(repository)

        viewModel.state.test {
            awaitItem() // Initial state

            viewModel.onIntent(TravelIntent.UpdateDestination("Munnar"))
            awaitItem()

            viewModel.onIntent(TravelIntent.IncrementChildren)
            val updatedGroup = awaitItem()
            assertEquals(2, updatedGroup.adultsCount)
            assertEquals(1, updatedGroup.childrenCount)

            // 1735689600000L = Jan 1, 2025; + 2 days = Jan 3, 2025 (3 days inclusive)
            viewModel.onIntent(TravelIntent.UpdateDateRange(1735689600000L, 1735862400000L))
            val datedState = awaitItem()
            assertEquals(3L, datedState.totalDays)

            viewModel.onIntent(TravelIntent.GenerateItinerary)
            awaitItem() // Loading state
            val successState = awaitItem()

            assertNotNull(successState.itinerary)
            assertEquals("Munnar", successState.itinerary?.destination)
            assertEquals(1, successState.itinerary?.days?.size)
        }
    }
}