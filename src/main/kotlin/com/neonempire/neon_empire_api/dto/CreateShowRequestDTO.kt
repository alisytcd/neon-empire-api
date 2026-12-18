package com.neonempire.neon_empire_api.dto

import jakarta.validation.constraints.FutureOrPresent
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import org.hibernate.validator.constraints.URL
import java.time.LocalDate

data class CreateShowRequestDTO (

    @field:NotBlank(message = "The 'venue' is required.")
    val venue: String,

    @field:NotBlank(message = "The 'city' is required.")
    val city: String,

    @field:NotNull(message = "The 'date' is required.")
    @field:FutureOrPresent(message = "The 'date' provided in the input must be a present or future date.")
    val date: LocalDate?,

    @field:URL(protocol = "https", message = "The 'ticketLink' must be a valid https URL.")
    val ticketLink: String? = null

)
