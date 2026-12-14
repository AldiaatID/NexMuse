package com.museai.container.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyQuotaIndicatorTest {
    @Test fun mapsUsageToTheExistingRemainingLabel() {
        assertNull(remainingWeeklyQuota(null))
        assertEquals(37, remainingWeeklyQuota(63))
        assertEquals(100, remainingWeeklyQuota(0))
        assertEquals(0, remainingWeeklyQuota(100))
    }

    @Test fun guardsUnexpectedValuesAndUsesATwentyPercentWarning() {
        assertEquals(100, remainingWeeklyQuota(Int.MIN_VALUE))
        assertEquals(0, remainingWeeklyQuota(Int.MAX_VALUE))
        assertTrue(isWeeklyQuotaLow(0))
        assertTrue(isWeeklyQuotaLow(20))
        assertFalse(isWeeklyQuotaLow(21))
    }
}
