package com.example.data.model

object PhoneValidator {
    private val KNOWN_FAKE_SUBSCRIBERS = setOf(
        "0123456789",
        "1234567890",
        "9876543210",
        "8765432109",
        "7654321098",
        "6543210987",
        "9988776655",
        "8877665544",
        "7766554433",
        "6655443322",
        "9999999999",
        "8888888888",
        "7777777777",
        "6666666666",
        "9000000000",
        "8000000000",
        "7000000000",
        "6000000000",
        "9123456789",
        "8123456789",
        "7123456789",
        "6123456789",
        "9876501234",
        "6789012345",
        "9876598765",
        "9999900000",
        "9999911111",
        "8888800000",
        "7777700000",
        "6666600000",
        "9898989898",
        "9797979797",
        "9696969696",
        "9595959595",
        "9494949494",
        "9393939393",
        "9292929292",
        "9191919191",
        "9090909090",
        "8989898989",
        "8787878787",
        "7878787878",
        "7676767676",
        "6767676767",
        "6565656565",
        "9988998899",
        "8877887788",
        "7766776677",
        "6655665566",
        "9876543211",
        "9988776600",
        "9012345678",
        "8012345678",
        "7012345678",
        "6012345678",
        "9876512345",
        "9876567890",
        "1234512345",
        "9999999990",
        "8888888880",
        "7777777770",
        "6666666660",
        "9811111111",
        "9822222222",
        "9800000000"
    )

    private val SEQUENTIAL_RUNS = listOf(
        "01234", "12345", "23456", "34567", "45678", "56789", "67890",
        "98765", "87654", "76543", "65432", "54321", "43210"
    )

    fun normalizeToE164(raw: String): String {
        val trimmed = raw.trim().replace(" ", "").replace("-", "").replace("(", "").replace(")", "")
        val digits = trimmed.filter { it.isDigit() }
        return when {
            trimmed.startsWith("+") && digits.length in 10..15 -> "+$digits"
            digits.length == 10 -> "+91$digits"
            digits.length == 11 && digits.startsWith("0") -> "+91${digits.drop(1)}"
            digits.length == 12 && digits.startsWith("91") -> "+$digits"
            digits.length in 10..15 -> "+$digits"
            else -> raw.trim()
        }
    }

    fun validatePersonalMobile(
        raw: String,
        fieldLabel: String = "Mobile number"
    ): Result<String> {
        val compact = raw.trim()
        if (compact.isEmpty()) {
            return Result.failure(IllegalArgumentException("$fieldLabel is required so delivery can contact you."))
        }
        val allowedChars = compact.allIndexed { idx, ch ->
            ch.isDigit() || ch == ' ' || ch == '-' || ch == '(' || ch == ')' || (ch == '+' && idx == 0)
        }
        if (!allowedChars) {
            return Result.failure(
                IllegalArgumentException("$fieldLabel can only contain digits and optional country code (+).")
            )
        }

        val digits = compact.filter { it.isDigit() }
        val normalized = normalizeToE164(compact)
        val e164Digits = normalized.removePrefix("+")

        if (!normalized.startsWith("+") || e164Digits.length !in 10..15) {
            return Result.failure(
                IllegalArgumentException("Enter a valid 10-digit real $fieldLabel (e.g. +91 9835XXXXXX).")
            )
        }
        if (e164Digits.startsWith("0")) {
            return Result.failure(
                IllegalArgumentException("$fieldLabel has an invalid country code.")
            )
        }

        val subscriber = when {
            e164Digits.startsWith("91") -> {
                if (e164Digits.length != 12) {
                    return Result.failure(
                        IllegalArgumentException("Indian $fieldLabel (+91) must have exactly 10 digits.")
                    )
                }
                val local = e164Digits.substring(2)
                if (local.first() !in '6'..'9') {
                    return Result.failure(
                        IllegalArgumentException("Fake/invalid $fieldLabel! Indian mobile numbers must start with 6, 7, 8, or 9.")
                    )
                }
                local
            }
            e164Digits.startsWith("1") -> {
                if (e164Digits.length != 11) {
                    return Result.failure(
                        IllegalArgumentException("Enter a valid 10-digit number after +1.")
                    )
                }
                val local = e164Digits.substring(1)
                if (local.first() in listOf('0', '1')) {
                    return Result.failure(
                        IllegalArgumentException("Invalid area code in $fieldLabel.")
                    )
                }
                local
            }
            else -> {
                if (digits.length < 10) {
                    return Result.failure(
                        IllegalArgumentException("Enter a valid real $fieldLabel.")
                    )
                }
                e164Digits.takeLast(10)
            }
        }

        if (isFakeOrDummyPattern(subscriber)) {
            return Result.failure(
                IllegalArgumentException("Fake ya test number allowed nahi hai! Apna real working $fieldLabel dalein taaki delivery team aapko call kar sake.")
            )
        }

        return Result.success(normalized)
    }

    fun isValidRealMobile(raw: String): Boolean = validatePersonalMobile(raw).isSuccess

    private fun isFakeOrDummyPattern(subscriber: String): Boolean {
        if (subscriber in KNOWN_FAKE_SUBSCRIBERS) return true
        // Reject numbers made of only 1 or 2 unique digits (e.g. 9988998899, 9090909090)
        if (subscriber.toSet().size <= 2) return true
        // Reject 5+ consecutive identical digits (e.g. 9811111234, 9000001234)
        if (hasConsecutiveIdenticalDigits(subscriber, 5)) return true
        // Reject sequential runs of 5+ ascending/descending digits (e.g. 98765xxxx, xxxx12345)
        if (SEQUENTIAL_RUNS.any { subscriber.contains(it) }) return true
        // Reject repeating halves (e.g. 9876598765)
        if (subscriber.length == 10 && subscriber.substring(0, 5) == subscriber.substring(5, 10)) return true
        // Reject repeating 2-digit blocks (e.g. 9898989898, 7676767676)
        if (subscriber.length == 10 &&
            subscriber.substring(0, 2).let { pair ->
                subscriber == pair.repeat(5)
            }
        ) return true
        return false
    }

    private fun hasConsecutiveIdenticalDigits(text: String, threshold: Int): Boolean {
        if (text.length < threshold) return false
        var run = 1
        for (i in 1 until text.length) {
            if (text[i] == text[i - 1]) {
                run++
                if (run >= threshold) return true
            } else {
                run = 1
            }
        }
        return false
    }

    private inline fun String.allIndexed(predicate: (Int, Char) -> Boolean): Boolean {
        for (i in indices) {
            if (!predicate(i, this[i])) return false
        }
        return true
    }
}
