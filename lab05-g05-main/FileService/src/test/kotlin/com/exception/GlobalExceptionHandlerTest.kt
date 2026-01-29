package com.exception

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus

class GlobalExceptionHandlerTest {
    private val handler = GlobalExceptionHandler()

    @Test
    fun `handleIllegalArgumentException returns bad request problem detail`() {
        val ex = IllegalArgumentException("bad input")
        val pd = handler.handleIllegalArgumentException(ex)
        assertEquals(HttpStatus.BAD_REQUEST.value(), pd.status)
        assertTrue(pd.detail!!.contains("bad input"))
        assertTrue(pd.type.toString().contains("invalid-request"))
    }

    @Test
    fun `handleGenericException returns internal server problem detail`() {
        val ex = Exception("oops")
        val pd = handler.handleGenericException(ex)
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), pd.status)
        assertTrue(pd.detail!!.contains("unexpected" ) || pd.detail!!.isNotEmpty())
    }
}
