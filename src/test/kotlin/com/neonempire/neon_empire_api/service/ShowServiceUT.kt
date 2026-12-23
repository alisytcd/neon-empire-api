package com.neonempire.neon_empire_api.service

import com.neonempire.neon_empire_api.dto.CreateShowRequestDTO
import com.neonempire.neon_empire_api.dto.UpdateShowRequestDTO
import com.neonempire.neon_empire_api.exception.ShowNotFoundException
import com.neonempire.neon_empire_api.model.Show
import com.neonempire.neon_empire_api.repository.ShowRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.`when`
import org.mockito.kotlin.any
import java.time.LocalDate
import kotlin.test.assertEquals
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.verify
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.Optional
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShowServiceUT {

    private val showRepository : ShowRepository = mock()
    private val fixedInstant = Instant.parse("2027-03-01T10:00:00Z")
    private val clock = Clock.fixed(fixedInstant, ZoneId.of("Europe/Dublin"))
    private val service = ShowService(showRepository, clock)

    @Test
    fun `getShows returns the repository's shows from the clock's current date onwards`(){
        val day = LocalDate.of(2027,3,1)
        val expectedShowsResult = listOf(
                Show (
                        id = 1L,
                        venue = "The Academy",
                        city = "Dublin",
                        date = LocalDate.of(2030, 1, 1),
                        ticketLink = "https://test.test.com"
                    ),
                Show (
                        id = 2L,
                        venue = "Whelans",
                        city = "Dublin",
                        date = LocalDate.of(2030, 2, 1),
                        ticketLink = null
                ),
                Show (
                        id = 3L,
                        venue = "Fred Zepplins",
                        city = "Cork",
                        date = LocalDate.of(2030, 3, 1),
                        ticketLink = "https://example.test.com"
                )
            )

        `when`(showRepository.findByDateGreaterThanEqualOrderByDateAsc(day)).thenReturn(expectedShowsResult)

        val actualResult = service.getShows()

        assertEquals(expectedShowsResult, actualResult)


    }

    @Test
    fun `getShows returns empty list when no shows exist`() {

        val day = LocalDate.now(clock)

        `when`(showRepository.findByDateGreaterThanEqualOrderByDateAsc(day)).thenReturn(emptyList())

        val actualResult = service.getShows()

        assertTrue(actualResult.isEmpty())
    }

    @Test
    fun `saveShow with no ticket link successfully saves`(){

        val expectedResult = Show (
            id = 1L,
            venue = "The Academy",
            city = "Dublin",
            date = LocalDate.of(2030, 1, 1)
        )

        `when`(showRepository.save(any<Show>())).thenReturn(expectedResult)

        val showRequest = CreateShowRequestDTO("The Academy","Dublin",LocalDate.of(2030, 1, 1))

        val actualResult = service.saveShow(showRequest)

        val showCaptor = argumentCaptor<Show>()

        verify(showRepository).save(showCaptor.capture())

        val capturedShow = showCaptor.firstValue

        assertNull(capturedShow.id)
        assertEquals("The Academy", capturedShow.venue)
        assertEquals("Dublin", capturedShow.city)
        assertEquals(LocalDate.of(2030, 1, 1), capturedShow.date)
        assertNull(capturedShow.ticketLink)


        assertEquals(expectedResult, actualResult)

    }

    @Test
    fun `saveShow with a ticket link successfully saves`(){

        val expectedResult = Show (
            id = 1L,
            venue = "The Academy",
            city = "Dublin",
            date = LocalDate.of(2030, 1, 1),
            ticketLink = "https://test.test.com"
        )

        `when`(showRepository.save(any<Show>())).thenReturn(expectedResult)

        val showRequest = CreateShowRequestDTO("The Academy","Dublin",LocalDate.of(2030, 1, 1),"https://test.test.com")

        val actualResult = service.saveShow(showRequest)

        val showCaptor = argumentCaptor<Show>()

        verify(showRepository).save(showCaptor.capture())

        val capturedShow = showCaptor.firstValue

        assertNull(capturedShow.id)
        assertEquals("The Academy", capturedShow.venue)
        assertEquals("Dublin", capturedShow.city)
        assertEquals(LocalDate.of(2030, 1, 1), capturedShow.date)
        assertEquals("https://test.test.com",capturedShow.ticketLink)


        assertEquals(expectedResult, actualResult)

    }

    @Test
    fun `updateShow successfully updates existing show`(){

        val expectedResult = Show (
            id = 1L,
            venue = "The Academy",
            city = "Dublin",
            date = LocalDate.of(2030, 1, 3),
            ticketLink = "https://test.test.com"
        )

        val priorShow = Show (
            id = 1L,
            venue = "The Olympia",
            city = "Dublin",
            date = LocalDate.of(2030, 1, 1),
            ticketLink = null
        )

        val updateShowRequestDTO = UpdateShowRequestDTO("The Academy", "Dublin", LocalDate.of(2030, 1, 3),"https://test.test.com")

        `when`(showRepository.findById(1L)).thenReturn(Optional.of(priorShow))

        `when`(showRepository.save(any<Show>())).thenReturn(expectedResult)

        val actualResult = service.updateShow(priorShow.id!!, updateShowRequestDTO)

        val showCaptor = argumentCaptor<Show>()

        verify(showRepository).save(showCaptor.capture())

        val capturedShow = showCaptor.firstValue

        assertEquals(1L, capturedShow.id)
        assertEquals("The Academy", capturedShow.venue)
        assertEquals("Dublin", capturedShow.city)
        assertEquals(LocalDate.of(2030, 1, 3), capturedShow.date)
        assertEquals("https://test.test.com",capturedShow.ticketLink)

        assertEquals(expectedResult.id, actualResult.id)
        assertEquals(expectedResult.venue, actualResult.venue)
        assertEquals(expectedResult.city, actualResult.city)
        assertEquals(expectedResult.date, actualResult.date)
        assertEquals(expectedResult.ticketLink, actualResult.ticketLink)


    }

    @Test
    fun `updateShow clears ticket link when none is provided`(){

        val expectedResult = Show (
            id = 1L,
            venue = "The Academy",
            city = "Dublin",
            date = LocalDate.of(2030, 1, 3),
            ticketLink = null
        )

        val priorShow = Show (
            id = 1L,
            venue = "The Olympia",
            city = "Dublin",
            date = LocalDate.of(2030, 1, 1),
            ticketLink = "https://test.test.com"
        )

        val updateShowRequestDTO = UpdateShowRequestDTO("The Academy", "Dublin", LocalDate.of(2030, 1, 3),null)

        `when`(showRepository.findById(1L)).thenReturn(Optional.of(priorShow))

        `when`(showRepository.save(any<Show>())).thenReturn(expectedResult)

        val actualResult = service.updateShow(priorShow.id!!, updateShowRequestDTO)

        val showCaptor = argumentCaptor<Show>()

        verify(showRepository).save(showCaptor.capture())

        val capturedShow = showCaptor.firstValue

        assertEquals(1L, capturedShow.id)
        assertEquals("The Academy", capturedShow.venue)
        assertEquals("Dublin", capturedShow.city)
        assertEquals(LocalDate.of(2030, 1, 3), capturedShow.date)
        assertEquals(null,capturedShow.ticketLink)

        assertEquals(expectedResult.id, actualResult.id)
        assertEquals(expectedResult.venue, actualResult.venue)
        assertEquals(expectedResult.city, actualResult.city)
        assertEquals(expectedResult.date, actualResult.date)
        assertEquals(expectedResult.ticketLink, actualResult.ticketLink)


    }

    @Test
    fun `updateShow throws exception when show id not found`(){

        val showId = 999L

        `when`(showRepository.findById(showId)).thenReturn(Optional.empty())

        val updateShowRequestDTO = UpdateShowRequestDTO("Central Park", "New York", LocalDate.of(2030, 1, 3))

        val exception = assertThrows<ShowNotFoundException>{

            service.updateShow(showId,updateShowRequestDTO)

        }

        assertEquals("Show with id $showId doesn't exist in the database." , exception.message)

        verify(showRepository, never()).save(any<Show>())

    }

    @Test
    fun `delete show successfully deletes existing show`(){

        val priorShow = Show (
            id = 1L,
            venue = "The Olympia",
            city = "Dublin",
            date = LocalDate.of(2030, 1, 1)
        )

        `when`(showRepository.findById(1L)).thenReturn(Optional.of(priorShow))

        service.deleteShow(1L)

        verify(showRepository).deleteById(1L)

    }

    @Test
    fun `deleteShow throws exception when show id not found`(){

        val showId = 999L

        `when`(showRepository.findById(showId)).thenReturn(Optional.empty())

        val exception = assertThrows<ShowNotFoundException>{

            service.deleteShow(showId)

        }

        assertEquals("Show with id $showId doesn't exist in the database." , exception.message)

        verify(showRepository, never()).deleteById(showId)

    }

    @ParameterizedTest
    @ValueSource(strings = ["", " "])
    fun `saveShow with blank ticketLink field saves the show with null value for ticketLink`(ticketLink: String){

        val expectedResult = Show (
            id = 1L,
            venue = "The Academy",
            city = "Dublin",
            date = LocalDate.of(2030, 1, 1),
            ticketLink = null
        )

        `when`(showRepository.save(any<Show>())).thenReturn(expectedResult)

        val showRequest = CreateShowRequestDTO("The Academy","Dublin",LocalDate.of(2030, 1, 1), ticketLink)

        val actualResult = service.saveShow(showRequest)

        val showCaptor = argumentCaptor<Show>()

        verify(showRepository).save(showCaptor.capture())

        val capturedShow = showCaptor.firstValue

        assertNull(capturedShow.id)
        assertEquals("The Academy", capturedShow.venue)
        assertEquals("Dublin", capturedShow.city)
        assertEquals(LocalDate.of(2030, 1, 1), capturedShow.date)
        assertNull(capturedShow.ticketLink)


        assertEquals(expectedResult, actualResult)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " "])
    fun `updateShow with blank ticketLink field saves the show with null value for ticketLink`(ticketLink: String){

        val expectedResult = Show (
            id = 1L,
            venue = "The Academy",
            city = "Dublin",
            date = LocalDate.of(2030, 1, 3),
            ticketLink = null
        )

        val priorShow = Show (
            id = 1L,
            venue = "The Olympia",
            city = "Dublin",
            date = LocalDate.of(2030, 1, 1),
            ticketLink = "https://test.test.com"
        )

        val updateShowRequestDTO = UpdateShowRequestDTO("The Academy", "Dublin", LocalDate.of(2030, 1, 3),ticketLink)

        `when`(showRepository.findById(1L)).thenReturn(Optional.of(priorShow))

        `when`(showRepository.save(any<Show>())).thenReturn(expectedResult)

        val actualResult = service.updateShow(priorShow.id!!, updateShowRequestDTO)

        val showCaptor = argumentCaptor<Show>()

        verify(showRepository).save(showCaptor.capture())

        val capturedShow = showCaptor.firstValue

        assertEquals(1L, capturedShow.id)
        assertEquals("The Academy", capturedShow.venue)
        assertEquals("Dublin", capturedShow.city)
        assertEquals(LocalDate.of(2030, 1, 3), capturedShow.date)
        assertEquals(null,capturedShow.ticketLink)

        assertEquals(expectedResult.id, actualResult.id)
        assertEquals(expectedResult.venue, actualResult.venue)
        assertEquals(expectedResult.city, actualResult.city)
        assertEquals(expectedResult.date, actualResult.date)
        assertEquals(expectedResult.ticketLink,actualResult.ticketLink)
    }
}