package inc.`fun`.joyride

import org.junit.Assert.*
import org.junit.Test

class SessionApprovalTest {
    @Test fun requiresExplicitReviewAndCannotBeReusedForAnotherApp() {
        val grant = SessionApproval()
        assertFalse(grant.allow(StartScreen.WHATSAPP, 0))
        grant.request()
        assertTrue(grant.reviewing)
        assertFalse(grant.valid(1))
        assertTrue(grant.allow(StartScreen.WHATSAPP, 2))
        assertFalse(grant.allow(StartScreen.PHONE, 3))
        assertEquals(StartScreen.WHATSAPP, grant.consume(4))
        assertNull(grant.consume(5))
        assertFalse(grant.reviewing)
    }

    @Test fun newStartCancelAndTimeoutAllDiscardPriorConsent() {
        val grant = SessionApproval()
        grant.request()
        assertTrue(grant.allow(StartScreen.MESSAGES, 100))
        grant.reset()
        assertNull(grant.consume(200))
        grant.request()
        assertTrue(grant.allow(StartScreen.PHONE, 500))
        grant.request()
        assertNull(grant.consume(501))
        grant.request()
        assertTrue(grant.allow(StartScreen.HOME, 1_000))
        assertTrue(grant.valid(120_999))
        assertNull(grant.consume(121_000))
        assertNull(SessionApproval().consume(1_010))
    }
}
