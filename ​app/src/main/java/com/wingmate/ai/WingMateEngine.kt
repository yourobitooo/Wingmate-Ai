package com.wingmate.ai

data class ReplyOption(val text: String, val tip: String)

data class InterestRead(val score: Int, val verdict: String, val tip: String)

object WingMateEngine {

    val tones = listOf("Witty", "Flirty", "Chill", "Bold", "Sweet", "Nerdy", "Attitude", "Rizzing")

    fun analyzeInterest(text: String): InterestRead {
        val clean = text.trim()
        if (clean.isEmpty()) {
            return InterestRead(65, "Ready to read", "Paste or scan their message to check the vibe.")
        }
        val lower = clean.lowercase()
        var score = 58
        if (clean.length > 40) score += 10
        if (lower.contains("?")) score += 12
        if (Regex("omg|love|definitely|down|yes|lol|lmao|haha|accha|sahi|mast|chal|haan|hnn|bilkul").containsMatchIn(lower)) score += 9
        if (Regex("coffee|ramen|spot|try|dinner|drink|chai|momos|milte|plan|gghum").containsMatchIn(lower)) score += 10
        if (Regex("no reply|2 days|ghost|seen|quiet|busy|baad me").containsMatchIn(lower)) score -= 22
        if (clean.length < 18 && Regex("^haha|^ok|^cool|^nice|^yeah|^idk|^hmm|^acha|^thik").containsMatchIn(lower)) score -= 14
        score = score.coerceIn(22, 96)

        val (verdict, tip) = when {
            score >= 82 -> "High interest" to "Green lights. Seedha plan bana lo while vibe is hot."
            score <= 45 -> "Low / stalled" to "Short, playful aur zero-pressure rakho."
            else -> "Warm vibe" to "Match their energy and end with an easy hook."
        }
        return InterestRead(score, verdict, tip)
    }

    fun generateReplies(
        chatText: String,
        tone: String,
        intensity: Int,
        language: String = "EN"
    ): List<ReplyOption> {
        val isHinglish = language.equals("Hinglish", ignoreCase = true)
        val lower = chatText.lowercase()
        val custom = mutableListOf<ReplyOption>()

        if (isHinglish) {
            if (Regex("no reply|2 days|ghost|seen|quiet|gyi|gaye").containsMatchIn(lower)) {
                custom += ReplyOption("Arey itna suspense? Ek coffee owe karti ho ab mere reply ka.", "Playful callback")
                custom += ReplyOption("Chat so gayi thi toh quick round: chai ya cold coffee?", "Easy reset")
            } else if (Regex("night|owl|late|3am|2am|neend|raat").containsMatchIn(lower)) {
                custom += ReplyOption("Night owl bolke 12 baje so jaati ho ya proper 3am gang?", "Funny hook")
                custom += ReplyOption("Chalo accha hai, raat ko meri tarah koi toh jaag raha hai.", "Shared vibe")
            } else if (Regex("coffee|chai|momos|ramen|spot|cafe|milte|plan").containsMatchIn(lower)) {
                custom += ReplyOption("Done scene hai — is week milte hain. Day tum bolo, spot mera.", "Direct plan")
                custom += ReplyOption("Sorted! Weekday spontaneous mission ya proper weekend?", "Binary close")
            }
        } else {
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
        }

        val pool = if (isHinglish) hinglishPool(tone) else englishPool(tone)
        return (custom + pool.shuffled()).take(3).map { opt ->
            when (intensity) {
                1 -> opt.copy(text = opt.text.replace(" — ", ", "), tip = "${opt.tip} • Low-key")
                3 -> opt.copy(
                    text = if (opt.text.endsWith("?")) opt.text else "${opt.text.removeSuffix(".")} — tumhara move.",
                    tip = "${opt.tip} • Bold"
                )
                else -> opt
            }
        }
    }

    private fun hinglishPool(tone: String): List<ReplyOption> = when (tone.lowercase()) {
        "attitude" -> listOf(
            ReplyOption("Cute opinion hai. Accha hai main validation chase nahi karta — convince karo mujhe.", "Unbothered edge"),
            ReplyOption("Time thoda selective hoon main, toh milne pe isse better energy laana.", "High standards"),
            ReplyOption("Har kisi ko itna smooth reply nahi milta, momentum waste mat karo.", "Confident attitude"),
            ReplyOption("Jo bhi bolo, vibe toh abhi bhi mere side hai. Tumhara turn impress karne ka.", "Bold push-pull")
        )
        "rizzing" -> listOf(
            ReplyOption("Lucky ho ki hum pehle offline nahi mile — tumhara poora schedule bigaad deta main.", "Smooth rizz"),
            ReplyOption("Focus karne ki koshish kar raha tha, aur tum full-time distraction ban rahi ho.", "Magnetic charm"),
            ReplyOption("Sambhal ke, aise hi baat karti rahi toh is saal ka favorite plot twist ban jaogi.", "Cinematic vibe"),
            ReplyOption("Sach bolu? Tumhari vibe aisi hai jispe log gaane likhte hain aur phir bhi kam pad jaata hai.", "Bold rizz")
        )
        "flirty" -> listOf(
            ReplyOption("Itna easy mat bano baat karne ke liye, focus bigad raha hai mera.", "Warm flirt"),
            ReplyOption("Mujhe lag raha hai tumhare saath hang out karna mera favorite mistake hoga.", "Playful tension"),
            ReplyOption("Bas itna kaafi tha — bonus points mil gaye tumhe.", "Light tease")
        )
        "chill" -> listOf(
            ReplyOption("Fair hai yaar, respect. Meri tarah ka hi vibe lag raha hai.", "Relaxed energy"),
            ReplyOption("Sahi hai, iska shauk kaise laga tumhe?", "Easy curiosity"),
            ReplyOption("Simple question: cold coffee date ya evening drive?", "Binary hook")
        )
        "bold" -> listOf(
            ReplyOption("Itni texting kaafi hai — is week milte hain, real life me vibe test karte hain.", "Direct close"),
            ReplyOption("Texting cool hai, par real me main better hoon. Thursday ya Friday?", "Two-option ask"),
            ReplyOption("Sambhal ke, itna bold bol rahi ho toh main sach me hold kar lunga.", "Short & bold")
        )
        "sweet" -> listOf(
            ReplyOption("Sach batau? Ye padhke genuinely smile aa gayi — din ka best text.", "Warm sincerity"),
            ReplyOption("Kitni honest aur pyari vibe hai tumhari. Aur batao?", "Gentle curiosity"),
            ReplyOption("Accha hua match kiya, tumhare saath baat karke bada accha lag raha hai.", "Easy kindness")
        )
        "nerdy" -> listOf(
            ReplyOption("Plot twist: aaj ka exact side quest unlock ho gaya.", "Light geek humor"),
            ReplyOption("Mere algorithm ne tumhe seedha top leaderboard pe daal diya.", "Playful nerd line"),
            ReplyOption("Lore drop solid tha. Casual fan ya full deep-dive?", "Invites banter")
        )
        else -> listOf(
            ReplyOption("Pehle warn kar du, main logon ke takes sirf offline argue karne ke baad judge karta hoon.", "Push-pull wit"),
            ReplyOption("Ye toh wahi habit hai jo main encourage kar dunga galti se.", "Self-aware humor"),
            ReplyOption("Badhiya, matlab hum officially small talk skip kar rahe hain?", "Raises the pace")
        )
    }

    private fun englishPool(tone: String): List<ReplyOption> = when (tone.lowercase()) {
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

    fun generateOpeners(
        category: String,
        detail: String,
        tone: String,
        language: String = "EN"
    ): List<ReplyOption> {
        val isHinglish = language.equals("Hinglish", ignoreCase = true)
        val topic = detail.split(",").firstOrNull()?.trim().orEmpty()
        if (isHinglish) {
            return when (category) {
                "Revive" -> listOf(
                    ReplyOption(
                        if (topic.isNotEmpty()) "Abhi $topic dekha aur seedha tumhara chat yaad aa gaya. Kaisa chal raha hai week?"
                        else "Awkward 'hey stranger' skip karte hain — is week ki ek acchi baat batao.",
                        "Warm reset"
                    ),
                    ReplyOption("Plot twist: is chat ko ek aur life de raha hoon. Coffee ya spontaneous drive?", "Confident restart"),
                    ReplyOption("Quick debate: momos steamed ya tandoori?", "Fun Hinglish hook")
                )
                "Pickup" -> generateReplies(topic, tone, 2, "Hinglish")
                else -> if (topic.isNotEmpty()) {
                    listOf(
                        ReplyOption("Profile pe $topic dekh ke seedha swipe right banta tha. Sach me expert ho ya bas aesthetic?", "Profile hook"),
                        ReplyOption("Do options: boring small talk, ya seedha $topic pe debate?", "Playful opener"),
                        ReplyOption("Scroll karne wala tha par $topic dikh gaya. Story batao iske peeche?", "Natural curiosity")
                    )
                } else {
                    listOf(
                        ReplyOption("Sach bolna: profile carefully banaya tha ya pehli 4 blur-free photos daal di?", "Playful cold-read"),
                        ReplyOption("Rapid round: late-night drive with songs ya hidden cafe?", "Easy either-or"),
                        ReplyOption("Tum 'best food spot pata hai' wali vibe deti ho. Confirm ya deny?", "Fun compliment")
                    )
                }
            }
        }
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
            "Pickup" -> generateReplies(topic, tone, 2, "EN")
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
