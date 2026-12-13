package com.aprifinance.app.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHashUtilTest {
  @Test
  fun hashesAndVerifiesPin() {
    val hash = PinHashUtil.hashPin("4829")
    assertTrue(PinHashUtil.verifyPin("4829", hash))
    assertFalse(PinHashUtil.verifyPin("0000", hash))
  }
}
