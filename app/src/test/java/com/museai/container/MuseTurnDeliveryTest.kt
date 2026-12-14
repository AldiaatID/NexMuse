package com.museai.container

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MuseTurnDeliveryTest {
    @Test fun preflightFailureIsSafeToRetry() {
        assertTrue(MuseTurnDelivery().safeToRetry)
    }

    @Test fun explicitNotClickedStatesCanBeRetried() {
        for (state in listOf("unavailable", "outside")) {
            val delivery = MuseTurnDelivery()
            delivery.beginSend()
            delivery.observeSend(state)
            assertTrue(delivery.safeToRetry)
        }
    }

    @Test fun missingCallbackAndUnexpectedStateAreNotSafe() {
        for (state in listOf(null, "unknown")) {
            val delivery = MuseTurnDelivery()
            delivery.beginSend()
            assertFalse(delivery.safeToRetry)
            delivery.observeSend(state)
            assertFalse(delivery.safeToRetry)
        }
    }

    @Test fun clickingSendBlocksRetryEvenIfNoReplyEverArrives() {
        val delivery = MuseTurnDelivery()
        delivery.beginSend()
        delivery.observeSend("unavailable")
        delivery.beginSend()
        delivery.observeSend("clicked")
        assertFalse(delivery.safeToRetry)
    }
}
