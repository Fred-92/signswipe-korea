package com.signswipe.korea

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppIdentityTest {
    @Test
    fun `application identity is stable and user visible`() {
        assertEquals("com.signswipe.korea", AppIdentity.applicationId)
        assertFalse(AppIdentity.displayName.isBlank())
    }
}
