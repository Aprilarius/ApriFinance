package com.aprifinance.app.core.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object CalculatorEngine {
  private val mathContext = MathContext(16, RoundingMode.HALF_UP)
  private val hundred = BigDecimal(100)

  /**
   * Evaluates a user-entered arithmetic expression such as "12.50+3*2" or "100-15%"
   * and returns the result in minor units (100 minor units = 1.00 major unit),
   * or null if the expression cannot produce a valid non-negative number.
   */
  fun evaluateToMinorUnits(rawExpression: String): Long? {
    val result = evaluateDecimal(rawExpression) ?: return null
    if (result < BigDecimal.ZERO) return 0L
    return result.multiply(hundred).setScale(0, RoundingMode.HALF_UP).toLong()
  }

  /**
   * Evaluates a user-entered arithmetic expression to a formatted display string
   * (e.g. "25.50" or "25"), or null if invalid.
   */
  fun evaluateToDisplay(rawExpression: String): String? {
    val result = evaluateDecimal(rawExpression) ?: return null
    val scaled = result.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
    return if (scaled.scale() <= 0) {
      scaled.setScale(0, RoundingMode.HALF_UP).toPlainString()
    } else {
      scaled.toPlainString()
    }
  }

  fun evaluateDecimal(rawExpression: String): BigDecimal? {
    val cleaned = rawExpression
      .replace(',', '.')
      .replace('×', '*')
      .replace('÷', '/')
      .replace(" ", "")
      .trimEnd('+', '-', '*', '/')

    if (cleaned.isEmpty()) return null

    val tokens = tokenize(cleaned) ?: return null
    if (tokens.isEmpty()) return null

    return try {
      val rpn = toRpn(tokens) ?: return null
      evalRpn(rpn)
    } catch (_: ArithmeticException) {
      null
    } catch (_: NumberFormatException) {
      null
    }
  }

  private sealed interface Token {
    data class Num(val value: BigDecimal) : Token
    data class Op(val symbol: Char) : Token
  }

  private fun tokenize(expr: String): List<Token>? {
    val tokens = mutableListOf<Token>()
    var i = 0
    while (i < expr.length) {
      val ch = expr[i]
      when {
        ch.isDigit() || ch == '.' -> {
          val start = i
          var dotCount = 0
          while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
            if (expr[i] == '.') dotCount++
            if (dotCount > 1) return null
            i++
          }
          var numStr = expr.substring(start, i)
          if (numStr == ".") numStr = "0"
          var value = BigDecimal(numStr)
          if (i < expr.length && expr[i] == '%') {
            i++
            // If preceded by + or -, percentage applies to the running left value;
            // otherwise treat as value / 100.
            value = value.divide(hundred, mathContext)
            if (tokens.size >= 2) {
              val prevOp = tokens.last() as? Token.Op
              val prevNum = tokens[tokens.size - 2] as? Token.Num
              if (prevOp != null && prevNum != null && (prevOp.symbol == '+' || prevOp.symbol == '-')) {
                value = prevNum.value.multiply(value, mathContext)
              }
            }
          }
          tokens.add(Token.Num(value))
        }

        ch == '-' && (tokens.isEmpty() || tokens.last() is Token.Op) -> {
          // Unary minus
          i++
          val start = i
          var dotCount = 0
          while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
            if (expr[i] == '.') dotCount++
            if (dotCount > 1) return null
            i++
          }
          if (start == i) return null
          tokens.add(Token.Num(BigDecimal("-" + expr.substring(start, i))))
        }

        ch in charArrayOf('+', '-', '*', '/') -> {
          if (tokens.isEmpty() || tokens.last() is Token.Op) return null
          tokens.add(Token.Op(ch))
          i++
        }

        else -> return null
      }
    }
    return tokens
  }

  private fun precedence(op: Char): Int = when (op) {
    '*', '/' -> 2
    '+', '-' -> 1
    else -> 0
  }

  private fun toRpn(tokens: List<Token>): List<Token>? {
    val output = mutableListOf<Token>()
    val ops = ArrayDeque<Token.Op>()
    for (token in tokens) {
      when (token) {
        is Token.Num -> output.add(token)
        is Token.Op -> {
          while (ops.isNotEmpty() && precedence(ops.last().symbol) >= precedence(token.symbol)) {
            output.add(ops.removeLast())
          }
          ops.addLast(token)
        }
      }
    }
    while (ops.isNotEmpty()) {
      output.add(ops.removeLast())
    }
    return output
  }

  private fun evalRpn(rpn: List<Token>): BigDecimal? {
    val stack = ArrayDeque<BigDecimal>()
    for (token in rpn) {
      when (token) {
        is Token.Num -> stack.addLast(token.value)
        is Token.Op -> {
          if (stack.size < 2) return null
          val b = stack.removeLast()
          val a = stack.removeLast()
          val res = when (token.symbol) {
            '+' -> a.add(b, mathContext)
            '-' -> a.subtract(b, mathContext)
            '*' -> a.multiply(b, mathContext)
            '/' -> {
              if (b.compareTo(BigDecimal.ZERO) == 0) return null
              a.divide(b, mathContext)
            }
            else -> return null
          }
          stack.addLast(res)
        }
      }
    }
    return stack.singleOrNull()
  }
}
