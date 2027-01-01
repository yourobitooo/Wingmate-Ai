package com.wingmate.ai

data class ReplyOption(val text: String, val tip: String)

data class InterestRead(val score: Int, val verdict: String, val tip: String)

object WingMateEngine {

    val tones = listOf("Witty", "Flirty", "Chill", "Bold", "Sweet", "Nerdy", "Attitude", "Rizzing")

    fun analyzeInterest(text: String): InterestRead {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return InterestRead(65, "Ready to read", "Paste their message to check the vibe.")
        }
        val lower = clean.lowercase()
        var score = 58
        if (clean.length > 40) score += 10
        if (lower.contains("?")) score += 12
        if (Regex("omg|love|definitely|down|yes|lol|lmao|haha").containsMatchIn(lower)) score += 9
        if (Regex("coffee|ramen|spot|try|dinner|drink").containsMatchIn(lower)) score += 10
        if (Regex("no reply|2 days|ghost|seen|quiet").containsMatchIn(lower)) score -= 24
        if (clean.length < 18 && Regex("^haha|^ok|^cool|^nice|^yeah|^idk").containsMatchIn(lower)) score -= 14
        score = score.coerceIn(22, 96)

        val (verdict, tip) = when {
            score >= 82 -> "High interest" to "Green lights. Pivot smoothly to a concrete plan."
            score <= 45 -> "Low / stalled" to "Keep it short, playful, and zero-pressure."
            else -> "Warm vibe" to "Match their energy and end with an easy hook."
        }
        return InterestRead(score, verdict, tip)
    }

    fun generateReplies(chatText: String, tone: String, intensity: Int): List<ReplyOption> {
        val lower = chatText.lowercase()
        val custom = mutableListOf<ReplyOption>()

        if (Regex("no reply|2 days|ghost|seen|quiet").containsMatchIn(lower)) {
            custom += ReplyOption("You disappeared right when I was about to defend my coffee order. Still owed a reply.", "Playful callback")
            custom += ReplyOption("Quick tiebreaker since the chat took a nap: sweet or savory breakfast?", "Zero-pressure reset")
        } else if (Regex("night|owl|late|3am|2am").containsMatchIn(lower)) {
            custom += ReplyOption("Night owl is doing a lot of heavy lifting here — 12am or actually 3am?", "Funny hook")
            custom += ReplyOption("Good, I needed someone else awake when normal people quit for the day.", "Shared vibe")
        } else if (Regex("ramen|coffee|spot|cafe|try|pizza").containsMatchIn(lower)) {
            custom += ReplyOption("Say no more — I'm free this week. You pick the night, I'll handle the spot.", "Direct plan")
            custom += ReplyOption("Sold. Spontaneous weeknight mission or weekend proper?", "Binary close")
        }

        val pool = when (tone.lowercase()) {
            "attitude" -> listOf(
                ReplyOption("Cute take. Good thing I don't chase validation — convince me why I should agree.", "Unbothered edge"),
                ReplyOption("I'm selective with my time, so bring more than that energy in person.", "High standards"),
                ReplyOption("Not everyone gets a second reply like this, don't waste the momentum.", "Confident push-pull"),
                ReplyOption("Say what you want, I still run the room. Your turn to impress me.", "Bold attitude")
            )
            "rizzing" -> listOf(
                ReplyOption("Honestly you're lucky I didn't meet you in person first — I'd have ruined your schedule.", "Smooth rizz"),
                ReplyOption("I'm trying to stay focused today, and you're making it look like a full-time distraction.", "Magnetic charm"),
                ReplyOption("Careful — keep talking like that and you'll end up my favorite plot twist this year.", "Cinematic tension"),
                ReplyOption("You've got the kind of vibe people write songs about and still don't get right.", "Bold compliment")
            )
            "flirty" -> listOf(
                ReplyOption("You're making it pretty hard to focus on anything else today.", "Warm flirt"),
                ReplyOption("I have a feeling hanging out with you is my favorite mistake waiting to happen.", "Playful tension"),
                ReplyOption("Say less — you just earned yourself bonus points for that one.", "Light tease")
            )
            "chill" -> listOf(
                ReplyOption("Honestly respect that. Sounds like my kind of pace.", "Relaxed energy"),
                ReplyOption("Wait I'm actually into that. How'd you get hooked on it?", "Easy curiosity"),
                ReplyOption("Fair enough. Coffee person or spontaneous evening walk?", "Binary hook")
            )
            "bold" -> listOf(
                ReplyOption("Enough texting — let's grab coffee this week and test this vibe in real life.", "Direct close"),
                ReplyOption("Texting you is fun, I'm way better in person. Thursday or Friday?", "Two-option ask"),
                ReplyOption("Careful, keep talking like that and I'll actually hold you to it.", "Short & bold")
            )
            "sweet" -> listOf(
                ReplyOption("Okay I genuinely smiled reading that — best text I've gotten today.", "Warm sincerity"),
                ReplyOption("Love how unapologetically you that sounds. Tell me more?", "Gentle curiosity"),
                ReplyOption("Glad we matched, you actually have great energy over text.", "Easy kindness")
            )
            "nerdy" -> listOf(
                ReplyOption("Plot twist: this is the exact side quest I was hoping to unlock today.", "Light geek humor"),
                ReplyOption("My algorithm just bumped you to the top of the leaderboard.", "Playful nerd line"),
                ReplyOption("Respect the lore drop. Casual fan or full deep-dive?", "Invites banter")
            )
            else -> listOf(
                ReplyOption("Fair warning, I only judge people's takes after arguing about them in person.", "Push-pull wit"),
                ReplyOption("That sounds dangerously like a personality trait I'd end up encouraging.", "Self-aware humor"),
                ReplyOption("Okay cool, so we're officially skipping the small talk part now?", "Raises the pace")
            )
        }

        return (custom + pool.shuffled()).take(3).map { opt ->
            when (intensity) {
                1 -> opt.copy(text = opt.text.replace(" — ", ", "), tip = "${opt.tip} • Low-key")
                3 -> opt.copy(
                    text = if (opt.text.endsWith("?")) opt.text else "${opt.text.removeSuffix(".")} — your move.",
                    tip = "${opt.tip} • Bold"
                )
                else -> opt
            }
        }
    }

    fun generateOpeners(category: String, detail: String, tone: String): List<ReplyOption> {
        val topic = detail.split(",").firstOrNull()?.trim().orEmpty()
        return when (category) {
            "Revive" -> listOf(
                ReplyOption(
                    if (topic.isNotEmpty()) "Just saw something about $topic and thought of this chat. How's your week?"
                    else "Skipping the awkward 'hey stranger' — tell me one good thing about your week.",
                    "Warm reset"
                ),
                ReplyOption("Plot twist: giving this thread one more life. Coffee or spontaneous drive?", "Confident restart"),
                ReplyOption("Quick tiebreaker: pineapple on pizza, defend your stance.", "Easy hook")
            )
            "Pickup" -> generateReplies(topic, tone, 2)
            else -> if (topic.isNotEmpty()) {
                listOf(
                    ReplyOption("Okay $topic on your profile instantly bumped you up. Actually good at it or just the vibe?", "Profile hook"),
                    ReplyOption("Two options: boring small talk or we immediately debate $topic.", "Playful opener"),
                    ReplyOption("Almost kept scrolling until I saw $topic. What's the story behind it?", "Natural curiosity")
                )
            } else {
                listOf(
                    ReplyOption("Real talk: did you curate your profile or pick the first 4 blurry photos that looked cool?", "Playful cold-read"),
                    ReplyOption("Rapid round: late-night drive with great playlists or hidden cafe?", "Easy either-or"),
                    ReplyOption("You give off 'always knows the best food spot' vibes. Confirm or deny?", "Fun compliment")
                )
            }
        }
    }
}
