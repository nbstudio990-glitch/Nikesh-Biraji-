package com.example.data.model

import android.content.Context
import android.telephony.TelephonyManager
import java.util.Locale

data class DeviceCountry(
    val code: String,
    val name: String
)

private val KNOWN_CALLING_CODES = listOf(
    "+977" to DeviceCountry("NP", "Nepal"),
    "+880" to DeviceCountry("BD", "Bangladesh"),
    "+971" to DeviceCountry("AE", "United Arab Emirates"),
    "+966" to DeviceCountry("SA", "Saudi Arabia"),
    "+974" to DeviceCountry("QA", "Qatar"),
    "+965" to DeviceCountry("KW", "Kuwait"),
    "+968" to DeviceCountry("OM", "Oman"),
    "+973" to DeviceCountry("BH", "Bahrain"),
    "+91" to DeviceCountry("IN", "India"),
    "+92" to DeviceCountry("PK", "Pakistan"),
    "+94" to DeviceCountry("LK", "Sri Lanka"),
    "+65" to DeviceCountry("SG", "Singapore"),
    "+60" to DeviceCountry("MY", "Malaysia"),
    "+61" to DeviceCountry("AU", "Australia"),
    "+64" to DeviceCountry("NZ", "New Zealand"),
    "+44" to DeviceCountry("GB", "United Kingdom"),
    "+49" to DeviceCountry("DE", "Germany"),
    "+33" to DeviceCountry("FR", "France"),
    "+39" to DeviceCountry("IT", "Italy"),
    "+34" to DeviceCountry("ES", "Spain"),
    "+81" to DeviceCountry("JP", "Japan"),
    "+82" to DeviceCountry("KR", "South Korea"),
    "+86" to DeviceCountry("CN", "China"),
    "+55" to DeviceCountry("BR", "Brazil"),
    "+27" to DeviceCountry("ZA", "South Africa"),
    "+234" to DeviceCountry("NG", "Nigeria"),
    "+1" to DeviceCountry("US", "United States")
)

fun normalizeCountryCode(raw: String?): String? {
    val clean = raw?.trim()?.uppercase(Locale.US).orEmpty()
    return if (clean.length in 2..3 && clean.all { it in 'A'..'Z' }) clean else null
}

fun countryDisplayNameForCode(code: String): String {
    val locale = Locale.Builder().setRegion(code).build()
    val name = locale.getDisplayCountry(Locale.ENGLISH).trim()
    return name.takeIf { it.length >= 2 && !it.equals(code, ignoreCase = true) } ?: code
}

fun detectDeviceCountry(context: Context): DeviceCountry? {
    val tm = runCatching {
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    }.getOrNull()

    val candidates = listOf(
        tm?.networkCountryIso,
        tm?.simCountryIso,
        context.resources.configuration.locales.takeIf { !it.isEmpty }?.get(0)?.country,
        Locale.getDefault().country
    )

    val resolvedCode = candidates.firstNotNullOfOrNull { normalizeCountryCode(it) } ?: return null
    val resolvedName = countryDisplayNameForCode(resolvedCode).take(60)
    return DeviceCountry(code = resolvedCode, name = resolvedName)
}

fun countryFlagEmoji(countryCode: String?): String {
    val code = normalizeCountryCode(countryCode) ?: return "🌐"
    if (code.length != 2 || code == "ZZ") return "🌐"
    val first = 0x1F1E6 + (code[0].code - 'A'.code)
    val second = 0x1F1E6 + (code[1].code - 'A'.code)
    return String(Character.toChars(first)) + String(Character.toChars(second))
}

/**
 * Resolves a user's real country from synced profile fields first, then from the
 * verified E.164 phone calling code if the profile pre-dates country sync.
 * Returns "ZZ" ("Pending Sync") only when no real country signal exists yet.
 */
fun resolveUserCountry(user: UserProfile): DeviceCountry {
    val storedCode = normalizeCountryCode(user.countryCode)
    val storedName = user.countryName?.trim()?.takeIf { it.length >= 2 }
    if (storedCode != null && storedCode != "ZZ") {
        return DeviceCountry(
            code = storedCode,
            name = storedName ?: countryDisplayNameForCode(storedCode)
        )
    }
    if (storedName != null) {
        return DeviceCountry(code = storedCode ?: "ZZ", name = storedName)
    }
    val phone = (user.primaryPhone?.takeIf { it.isNotBlank() } ?: user.deliveryPhone).orEmpty().trim()
    if (phone.startsWith("+")) {
        KNOWN_CALLING_CODES.firstOrNull { (prefix, _) -> phone.startsWith(prefix) }?.let {
            return it.second
        }
    }
    return DeviceCountry(code = "ZZ", name = "Not Synced Yet")
}
