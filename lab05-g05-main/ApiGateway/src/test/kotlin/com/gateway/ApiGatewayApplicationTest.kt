package com.gateway

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header

@SpringBootTest
@AutoConfigureMockMvc
class ApiGatewayApplicationTest {

    @Autowired
    private lateinit var mvc: MockMvc

    @Test
    fun `context loads`() {
    }

    @Test
    fun `unauthenticated request to protected page redirects to login`() {
        mvc.perform(get("/dashboard").header("Accept", "text/html"))
            .andExpect(status().is3xxRedirection)
            .andExpect { result -> 
                val location = result.response.getHeader("Location")
                println("DEBUG: Location header is '$location'")
                if (location == null || !location.contains("/oauth2/authorization/keycloak")) {
                    throw AssertionError("Expected Location header to contain '/oauth2/authorization/keycloak', but was '$location'")
                }
            }
    }

    @Test
    fun `unauthenticated request to api returns 401`() {
        mvc.perform(get("/api/test"))
            .andExpect(status().isUnauthorized)
    }
}
