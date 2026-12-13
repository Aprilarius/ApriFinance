package com.aprifinance.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorEngineTest {
  @Test
  fun evaluatesSimpleAdditionAndDecimals() {
    assertEquals(1575L, CalculatorEngine.evaluateToMinorUnits("10.25+5.50"))
    assertEquals(1575L, CalculatorEngine.evaluateToMinorUnits("10,25+5,50"))
  }

  @Test
  fun respectsOperatorPrecedence() {
    assertEquals(1400L, CalculatorEngine.evaluateToMinorUnits("2+3*4"))
    assertEquals(1400L, CalculatorEngine.evaluateToMinorUnits("2+3×4"))
  }

  @Test
  fun evaluatesPercentagesRelativeToLeftOperand() {
    assertEquals(11500L, CalculatorEngine.evaluateToMinorUnits("100+15%"))
    assertEquals(8500L, CalculatorEngine.evaluateToMinorUnits("100-15%"))
  }

  @Test
  fun handlesTrailingOperatorsAndDivisionByZero() {
    assertEquals(2500L, CalculatorEngine.evaluateToMinorUnits("25+"))
    assertNull(CalculatorEngine.evaluateToMinorUnits("10/0"))
    assertNull(CalculatorEngine.evaluateToMinorUnits(""))
  }
}
