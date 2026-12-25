package com.neonempire.neon_empire_api.service

import com.neonempire.neon_empire_api.dto.CreateShowRequestDTO
import com.neonempire.neon_empire_api.dto.UpdateShowRequestDTO
import com.neonempire.neon_empire_api.exception.ShowNotFoundException
import com.neonempire.neon_empire_api.model.Show
import com.neonempire.neon_empire_api.repository.ShowRepository
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.LocalDate

@Service
class ShowService (
    private val showRepository: ShowRepository,
    private val clock : Clock
){
    fun getShows(): List<Show> {
        val today = LocalDate.now(clock)
        return showRepository.findByDateGreaterThanEqualOrderByDateAsc(today)
    }

    fun saveShow(showRequest : CreateShowRequestDTO) : Show {

        val ticketLink = if (showRequest.ticketLink.isNullOrBlank()) null else showRequest.ticketLink

        val show = Show(
            venue = showRequest.venue,
            city = showRequest.city,
            date = showRequest.date!!,
            ticketLink = ticketLink
        )
        return showRepository.save(show)
    }

    fun updateShow(showId : Long, updateShowRequest : UpdateShowRequestDTO) : Show {

        val ticketLink = if (updateShowRequest.ticketLink.isNullOrBlank()) null else updateShowRequest.ticketLink

        val show = showRepository.findById(showId)
            .orElseThrow{ShowNotFoundException("Show with id $showId doesn't exist in the database.")}

        show.venue = updateShowRequest.venue
        show.city = updateShowRequest.city
        show.date = updateShowRequest.date!!
        show.ticketLink = ticketLink

        showRepository.save(show)

        return show
    }
    fun deleteShow(showId : Long) {

        showRepository.findById(showId)
            .orElseThrow{ShowNotFoundException("Show with id $showId doesn't exist in the database.")}

        showRepository.deleteById(showId)

    }

}