package app.priors

import android.content.Context

/** The notification text: the day's guess-first question when one exists. Kept tiny for the skeleton build. */
object ReminderText {
    fun today(ctx: Context): Pair<String, String> =
        "Today's question" to "Guess first, then see what the evidence says."
}
