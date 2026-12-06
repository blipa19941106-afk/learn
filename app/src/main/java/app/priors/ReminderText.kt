package app.priors

import android.content.Context
import app.priors.model.Content
import app.priors.model.Daily
import app.priors.model.UserStore
import java.time.LocalDate

/** The notification text: the day's guess-first question, or a nudge towards due reviews. */
object ReminderText {
    fun today(ctx: Context): Pair<String, String> = try {
        val c = Content.load(ctx)
        val d = UserStore.read(ctx)
        val f = Daily.pick(c, d, LocalDate.now())
        val q = f?.predict?.q
        if (f != null && q != null && f.id !in d.guesses) "Guess first" to q
        else "Your review" to "A few questions are waiting. Recalling them is what makes them stick."
    } catch (e: Exception) {
        "Priors" to "Guess first, then see what the evidence says."
    }
}
