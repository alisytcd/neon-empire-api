package com.neonempire.neon_empire_api.integration

import com.neonempire.neon_empire_api.model.Show
import com.neonempire.neon_empire_api.model.User
import com.neonempire.neon_empire_api.repository.ShowRepository
import com.neonempire.neon_empire_api.service.JWTService
import org.hamcrest.collection.IsCollectionWithSize.hasSize
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.assertNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ShowIntegrationIT {

    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var showRepository: ShowRepository

    @Autowired
    lateinit var jwtService : JWTService

    @Autowired
    lateinit var clock: Clock

    @BeforeEach
    fun cleanDatabase() {
        showRepository.deleteAll()
    }

    private fun generateToken(userRole : User.Role) : String {
        val uuid = UUID.randomUUID()
        //create a jwt token with user or admin permissions
        return jwtService.generateToken(uuid, userRole)
    }

    @Test
    fun `GET shows returns 200 and an empty list when no shows exist in DB`(){
        mockMvc.perform(get("/content/shows"))
            .andExpect(status().isOk)
            .andExpect(content().json("[]"))
    }

    @Test
    fun `GET shows returns 200 and all shows from the clock's current date onwards`(){
        val today = LocalDate.now(clock)
        val lastWeek = today.minusWeeks(1)
        val nextMonth = today.plusMonths(1)

        showRepository.saveAll(
            listOf(
                Show(
                    venue = "Fred Zeppelins",
                    city = "Cork",
                    date = nextMonth
                ),
                Show(
                    venue = "The Academy",
                    city = "Dublin",
                    date = today,
                    ticketLink = "https://test.test.com"
                ),
                Show(
                    venue = "Cypress Avenue",
                    city = "Cork",
                    date = lastWeek
                )
            )
        )

        mockMvc.perform(get("/content/shows"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].venue").value("The Academy"))
            .andExpect(jsonPath("$[0].city").value("Dublin"))
            .andExpect(jsonPath("$[0].date").value(today.toString()))
            .andExpect(jsonPath("$[0].ticketLink").value("https://test.test.com"))
            .andExpect(jsonPath("$[1].venue").value("Fred Zeppelins"))
            .andExpect(jsonPath("$[1].city").value("Cork"))
            .andExpect(jsonPath("$[1].date").value(nextMonth.toString()))
            .andExpect(jsonPath("$[1].ticketLink").value(null))
            .andExpect(jsonPath("$",hasSize<Any>(2)))

    }

    @Test
    fun `user with admin role can POST show which returns a 200 status and successfully creates a show that persists in the DB`(){

        //create a jwt token with admin permissions
        val jwtToken = generateToken(User.Role.ADMIN)

        val nextWeek = LocalDate.now(clock).plusWeeks(1)
        val nextWeekString = nextWeek.toString()

        val requestShowJson = """
            {
                "venue" : "The Academy",
                "city" : "Dublin",
                "date" : "$nextWeekString",
                "ticketLink" : "https://test.test.com"
            }
        """.trimIndent()

        mockMvc.perform(post("/content/shows").header("Authorization", "Bearer $jwtToken")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestShowJson))
            .andExpect(status().isOk)
            .andExpect(jsonPath("venue").value("The Academy"))
            .andExpect(jsonPath("city").value("Dublin"))
            .andExpect(jsonPath("date").value(nextWeekString))
            .andExpect(jsonPath("ticketLink").value("https://test.test.com"))

        val showsInDatabase = showRepository.findAll()

        assertEquals(1,showsInDatabase.size)
        assertNotNull(showsInDatabase[0].id)
        assertEquals("The Academy",showsInDatabase[0].venue)
        assertEquals("Dublin", showsInDatabase[0].city)
        assertEquals(nextWeek,showsInDatabase[0].date)
        assertEquals("https://test.test.com",showsInDatabase[0].ticketLink)
    }

    @Test
    fun `user with admin role can POST show with no ticket link which returns a 200 status and successfully creates a show that persists in the DB`(){

        //create a jwt token with admin permissions
        val jwtToken = generateToken(User.Role.ADMIN)

        val nextWeek = LocalDate.now(clock).plusWeeks(1)
        val nextWeekString = nextWeek.toString()

        val requestShowJson = """
            {
                "venue" : "The Academy",
                "city" : "Dublin",
                "date" : "$nextWeekString"
            }
        """.trimIndent()

        mockMvc.perform(post("/content/shows").header("Authorization", "Bearer $jwtToken")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestShowJson))
            .andExpect(status().isOk)
            .andExpect(jsonPath("venue").value("The Academy"))
            .andExpect(jsonPath("city").value("Dublin"))
            .andExpect(jsonPath("date").value(nextWeekString))
            .andExpect(jsonPath("ticketLink").value(null))

        val showsInDatabase = showRepository.findAll()

        assertEquals(1,showsInDatabase.size)
        assertNotNull(showsInDatabase[0].id)
        assertEquals("The Academy",showsInDatabase[0].venue)
        assertEquals("Dublin", showsInDatabase[0].city)
        assertEquals(nextWeek,showsInDatabase[0].date)
        assertNull(showsInDatabase[0].ticketLink)
    }


    @Test
    fun `user with USER role can't make successful requests to POST show endpoint and receives a 403 status`(){

        val jwtToken = generateToken(User.Role.USER)

        val nextWeek = LocalDate.now(clock).plusWeeks(1)
        val nextWeekString = nextWeek.toString()

        val requestShowJson = """
            {
                "venue" : "The Academy",
                "city" : "Dublin",
                "date" : "$nextWeekString"
            }
        """.trimIndent()

        mockMvc.perform(post("/content/shows").header("Authorization", "Bearer $jwtToken")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestShowJson))
            .andExpect(status().isForbidden)

        //making sure nothing was saved in db
        assertEquals(0,showRepository.count())
    }

    @Test
    fun `POST show with invalid parameters produces a 400 Bad Request and nothing persists in DB`(){

        val jwtToken = generateToken( User.Role.ADMIN)

        val nextWeek = LocalDate.now(clock).plusWeeks(1)
        val nextWeekString = nextWeek.toString()

        val requestShowJson = """
            {
                "venue" : "",
                "city" : "Dublin",
                "date" : "$nextWeekString"
            }
        """.trimIndent()

        mockMvc.perform(post("/content/shows").header("Authorization", "Bearer $jwtToken")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestShowJson))
            .andExpect(status().isBadRequest)


        assertEquals(0,showRepository.count())
    }

    @ParameterizedTest
    @ValueSource(strings = ["abcd123", "http://test.test.com", "javascript:alert(1)"])
    fun `POST show with invalid ticket parameter produces a 400 Bad Request and nothing persists in DB`(ticketLink: String){

        val jwtToken = generateToken( User.Role.ADMIN)

        val nextWeek = LocalDate.now(clock).plusWeeks(1)
        val nextWeekString = nextWeek.toString()

        val requestShowJson = """
            {
                "venue" : "Whelans",
                "city" : "Dublin",
                "date" : "$nextWeekString",
                "ticketLink" : "$ticketLink"
            }
        """.trimIndent()

        mockMvc.perform(post("/content/shows").header("Authorization", "Bearer $jwtToken")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestShowJson))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fields.ticketLink").value("The 'ticketLink' must be a valid https URL."))


        assertEquals(0,showRepository.count())
    }

    @Test
    fun `a user with admin role calls PUT show successfully which returns a 200 and modifies the show and persists the change in the DB`(){

        val jwtToken = generateToken(User.Role.ADMIN)

        val today = LocalDate.now(clock)
        val nextWeek = today.plusWeeks(1)
        val nextMonth = today.plusMonths(1)
        val nextMonthString = nextMonth.toString()

        val show = showRepository.save(
                Show(
                venue = "The Academy",
                city = "Dublin",
                date = nextWeek
        ))

        val savedShowId = show.id!!

        val requestShowJson = """
            {
                "venue" : "The Olympia",
                "city" : "Dublin",
                "date" : "$nextMonthString",
                "ticketLink" : "https://test.test.com"
            }
        """.trimIndent()

        mockMvc.perform(put("/content/shows/${savedShowId}").header("Authorization", "Bearer $jwtToken")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestShowJson))
            .andExpect( status().isOk)
            .andExpect(jsonPath("venue").value("The Olympia"))
            .andExpect(jsonPath("date").value(nextMonthString))
            .andExpect(jsonPath("ticketLink").value("https://test.test.com"))

        val modifiedShow = showRepository.findAll()[0]

        assertEquals("The Olympia", modifiedShow.venue)
        assertEquals(nextMonth,modifiedShow.date)
        assertEquals("https://test.test.com", modifiedShow.ticketLink)

    }

    @Test
    fun `a user with user role can't successfully make requests to the PUT show endpoint and receives a 403`(){

        val jwtToken = generateToken(User.Role.USER)

        val today = LocalDate.now(clock)
        val nextWeek = today.plusWeeks(1)
        val nextMonth = today.plusMonths(1)
        val nextMonthString = nextMonth.toString()

        val show = showRepository.save(
            Show(
                venue = "The Academy",
                city = "Dublin",
                date = nextWeek
            ))

        val savedShowId = show.id!!

        val requestShowJson = """
            {
                "venue" : "The Olympia",
                "city" : "Dublin",
                "date" : "$nextMonthString"
            }
        """.trimIndent()

        mockMvc.perform(put("/content/shows/${savedShowId}").header("Authorization", "Bearer $jwtToken")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestShowJson))
            .andExpect( status().isForbidden)

        val savedShow = showRepository.findById(savedShowId).orElseThrow()

        assertEquals(savedShowId,savedShow.id)
        assertEquals("The Academy", savedShow.venue)
        assertEquals("Dublin",savedShow.city)
        assertEquals(nextWeek,savedShow.date)

    }

    @Test
    fun `PUT show with invalid parameters returns 400 and leaves existing show unchanged`(){

        val jwtToken = generateToken(User.Role.ADMIN)

        val today = LocalDate.now(clock)
        val nextWeek = today.plusWeeks(1)
        val nextMonth = today.plusMonths(1)
        val nextMonthString = nextMonth.toString()

        val show = showRepository.save(
            Show(
                venue = "The Academy",
                city = "Dublin",
                date = nextWeek
            ))

        val savedShowId = show.id!!

        val requestShowJson = """
            {
                "venue" : "",
                "city" : "Dublin",
                "date" : "$nextMonthString"
            }
        """.trimIndent()

        mockMvc.perform(put("/content/shows/${savedShowId}").header("Authorization", "Bearer $jwtToken")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestShowJson))
            .andExpect( status().isBadRequest)

        val savedShow = showRepository.findById(savedShowId).orElseThrow()

        assertEquals(savedShowId,savedShow.id)
        assertEquals("The Academy", savedShow.venue)
        assertEquals("Dublin",savedShow.city)
        assertEquals(nextWeek,savedShow.date)

    }

    @ParameterizedTest
    @ValueSource(strings = ["abcd123", "http://test.test.com", "javascript:alert(1)"])
    fun `PUT show with invalid ticketLink parameters returns 400 and leaves existing show unchanged`(ticketLink : String){

        val jwtToken = generateToken(User.Role.ADMIN)

        val today = LocalDate.now(clock)
        val nextWeek = today.plusWeeks(1)
        val nextMonth = today.plusMonths(1)
        val nextMonthString = nextMonth.toString()

        val show = showRepository.save(
            Show(
                venue = "The Academy",
                city = "Dublin",
                date = nextWeek
            ))

        val savedShowId = show.id!!

        val requestShowJson = """
            {
                "venue" : "Whelans",
                "city" : "Dublin",
                "date" : "$nextMonthString",
                "ticketLink" : "$ticketLink"
            }
        """.trimIndent()

        mockMvc.perform(put("/content/shows/${savedShowId}").header("Authorization", "Bearer $jwtToken")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestShowJson))
            .andExpect( status().isBadRequest)
            .andExpect(jsonPath("$.fields.ticketLink").value("The 'ticketLink' must be a valid https URL."))


        val savedShow = showRepository.findById(savedShowId).orElseThrow()

        assertEquals(savedShowId,savedShow.id)
        assertEquals("The Academy", savedShow.venue)
        assertEquals("Dublin",savedShow.city)
        assertEquals(nextWeek,savedShow.date)
        assertNull(savedShow.ticketLink)
    }

    @Test
    fun `PUT show with an id that doesn't exist in the DB produces a 404 and nothing persists in the DB`(){

        val jwtToken = generateToken(User.Role.ADMIN)

        val nextWeekString = LocalDate.now(clock).plusWeeks(1).toString()

        val requestShowJson = """
            {
                "venue" : "The Olympia",
                "city" : "Dublin",
                "date" : "$nextWeekString"
            }
        """.trimIndent()

        mockMvc.perform(put("/content/shows/9999").header("Authorization", "Bearer $jwtToken")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestShowJson))
            .andExpect( status().isNotFound)

        assertEquals(0,showRepository.count())
    }

    @Test
    fun `a user with admin role calls DELETE show endpoint successfully and deletes a show with a 204 response and show is deleted in DB`(){

        val jwtToken = generateToken(User.Role.ADMIN)

        val show = showRepository.save(
            Show(
                venue = "The Academy",
                city = "Dublin",
                date = LocalDate.now(clock).plusWeeks(1)
            ))

        val savedShowId = show.id!!

        mockMvc.perform(delete("/content/shows/${savedShowId}")
            .header("Authorization", "Bearer $jwtToken"))
            .andExpect( status().isNoContent)

        assertEquals(0,showRepository.count())
        assertFalse(showRepository.existsById(savedShowId))

    }

    @Test
    fun `a user with user role can't successfully call DELETE show endpoint and received 403 response with the show still persisting in db`(){

        val jwtToken = generateToken(User.Role.USER)

        val show = showRepository.save(
            Show(
                venue = "The Academy",
                city = "Dublin",
                date = LocalDate.now(clock).plusWeeks(1)
            ))

        val savedShowId = show.id!!

        mockMvc.perform(delete("/content/shows/${savedShowId}")
            .header("Authorization", "Bearer $jwtToken"))
            .andExpect( status().isForbidden)

        assertEquals(1,showRepository.count())
        assertTrue(showRepository.existsById(savedShowId))

    }

    @Test
    fun `DELETE show returns 404 when request is sent to delete a non-existent show`(){
        
        val jwtToken = generateToken(User.Role.ADMIN)

        val show = showRepository.save(
            Show(
                venue = "The Academy",
                city = "Dublin",
                date = LocalDate.now(clock).plusWeeks(1)
            ))

        mockMvc.perform(delete("/content/shows/9999")
            .header("Authorization", "Bearer $jwtToken"))
            .andExpect( status().isNotFound)

        assertEquals(1, showRepository.count())
        assertTrue(showRepository.existsById(show.id!!))

    }

    @Test
    fun `unauthenticated user cannot POST show and receives 401`() {

        val nextWeekString = LocalDate.now(clock).plusWeeks(1).toString()

        val requestShowJson = """
        {
            "venue": "The Academy",
            "city": "Dublin",
            "date": "$nextWeekString"
        }
    """.trimIndent()

        mockMvc.perform(
            post("/content/shows")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestShowJson)
        )
            .andExpect(status().isUnauthorized)

        assertEquals(0, showRepository.count())
    }

    @Test
    fun `unauthenticated user cannot PUT show and receives 401 with existing show unchanged`() {

        val today = LocalDate.now(clock)
        val nextWeek = today.plusWeeks(1)
        val nextMonth = today.plusMonths(1)
        val nextMonthString = nextMonth.toString()

        val show = showRepository.save(
            Show(
                venue = "The Academy",
                city = "Dublin",
                date = nextWeek
            )
        )

        val savedShowId = show.id!!

        val requestShowJson = """
        {
            "venue": "The Olympia",
            "city": "Dublin",
            "date": "$nextMonthString"
        }
    """.trimIndent()

        mockMvc.perform(
            put("/content/shows/$savedShowId")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestShowJson)
        )
            .andExpect(status().isUnauthorized)

        val savedShow = showRepository.findById(savedShowId).orElseThrow()

        assertEquals(savedShowId, savedShow.id)
        assertEquals("The Academy", savedShow.venue)
        assertEquals("Dublin", savedShow.city)
        assertEquals(nextWeek, savedShow.date)
    }

    @Test
    fun `unauthenticated user cannot DELETE show and receives 401 with show still persisted`() {

        val show = showRepository.save(
            Show(
                venue = "The Academy",
                city = "Dublin",
                date = LocalDate.now(clock).plusWeeks(1)
            )
        )

        val savedShowId = show.id!!

        mockMvc.perform(
            delete("/content/shows/$savedShowId")
        )
            .andExpect(status().isUnauthorized)

        assertEquals(1, showRepository.count())
        assertTrue(showRepository.existsById(savedShowId))
    }

    @Test
    fun `an admin user with expired JWT token receives a 401 when making admin requests` (){
        val userGuid = UUID.randomUUID()
        val userRole = User.Role.ADMIN
        val timeInstant = Instant.now().minusSeconds(17*60)
        val jwtToken = jwtService.generateToken(userGuid,userRole,timeInstant)

        val show = showRepository.save(
            Show(
                venue = "The Academy",
                city = "Dublin",
                date = LocalDate.now(clock).plusWeeks(1)
            ))

        val savedShowId = show.id!!

        mockMvc.perform(delete("/content/shows/${savedShowId}")
            .header("Authorization", "Bearer $jwtToken"))
            .andExpect( status().isUnauthorized)

        assertEquals(1,showRepository.count())
        assertTrue(showRepository.existsById(savedShowId))
    }


}