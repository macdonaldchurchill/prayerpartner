package app.prayerhelper.android.core.domain

/**
 * What the user has allowed for the optional AI features (decision D13). Off is the default and
 * stays off until the user turns it on after reading what is sent.
 */
enum class AiMode {
    /** Nothing is ever sent. */
    OFF,

    /** Only the prayer theme (for example "Healing and health") and the session type are sent. */
    THEME_ONLY,

    /** The theme, the session type and the text of the current prayer request are sent. */
    REQUEST_TEXT,
}
