package app.orcaandroid.core

/**
 * Which Bambu account realm the app should use.
 *
 * This is deliberately independent of the UI language: a Chinese-language UI may sign in to a
 * global account, and an English-language UI may sign in to a mainland China account.
 *
 * OBN routes only the exact country code "CN" to the China services; every other value selects the
 * global services. "US" is OBN's built-in default for the global realm, so keep passing it for
 * GLOBAL to preserve the previous behaviour (including the binding handshake).
 */
enum class BambuAccountRegion(val countryCode: String) {
    GLOBAL("US"),
    CN("CN");

    companion object {
        const val PREF_KEY = "bambu_account_region"

        /** A missing, unknown or retired value falls back to the global realm. */
        fun fromStored(value: String?): BambuAccountRegion =
            entries.firstOrNull { it.name == value } ?: GLOBAL
    }
}
