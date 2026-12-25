package com.neonempire.neon_empire_api.repository

import com.neonempire.neon_empire_api.model.Show
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate

interface ShowRepository : JpaRepository<Show, Long>{
    fun findByDateGreaterThanEqualOrderByDateAsc(date: LocalDate):List<Show>
}