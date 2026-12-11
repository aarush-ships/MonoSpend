package com.aarush.localtally.parser

object MerchantNormalizer {

    val DEFAULT_CATEGORIES = listOf(
        "Food & Dining",
        "Groceries",
        "Transport",
        "Shopping",
        "Bills & Utilities",
        "Subscriptions",
        "Health",
        "Education",
        "Entertainment",
        "Transfer",
        "Uncategorized"
    )

    private val BUILTIN_RULES: List<Pair<Regex, Pair<String, String>>> = listOf(
        Regex("""(?i)swiggy|instamart""") to ("Swiggy" to "Food & Dining"),
        Regex("""(?i)zomato""") to ("Zomato" to "Food & Dining"),
        Regex("""(?i)blinkit|grofers""") to ("Blinkit" to "Groceries"),
        Regex("""(?i)zepto""") to ("Zepto" to "Groceries"),
        Regex("""(?i)bigbasket|dmart|reliance\s*fresh|jiomart""") to ("Groceries" to "Groceries"),
        Regex("""(?i)starbucks|cafe\s*coffee|blue\s*tokai|third\s*wave|dominos|mcdonalds|kfc|burger\s*king""") to ("Cafe & QSR" to "Food & Dining"),
        Regex("""(?i)uber""") to ("Uber" to "Transport"),
        Regex("""(?i)ola\s*cabs|olacabs|rapido|blu\s*smart|irctc|metro|fastag|indian\s*oil|hpcl|bpcl""") to ("Transit & Fuel" to "Transport"),
        Regex("""(?i)amazon|amzn""") to ("Amazon" to "Shopping"),
        Regex("""(?i)flipkart|myntra|nykaa|ajio|meesho|decathlon""") to ("Shopping" to "Shopping"),
        Regex("""(?i)jio|airtel|vodafone|vi\s*prepaid|bsnl|bescom|tata\s*power|uppcl|electricity|broadband|act\s*fibernet""") to ("Bills & Utilities" to "Bills & Utilities"),
        Regex("""(?i)netflix|spotify|youtube|apple\.com|google\s*one|prime\s*video|hotstar|icloud|chatgpt|openai|claude""") to ("Subscriptions" to "Subscriptions"),
        Regex("""(?i)apollo|pharmeasy|1mg|netmeds|medplus|hospital|clinic|pharmacy""") to ("Health" to "Health"),
        Regex("""(?i)bookmyshow|pvr|inox|steam|playstation""") to ("Entertainment" to "Entertainment"),
        Regex("""(?i)coursera|udemy|ncert|allen|physics\s*wallah|school|college|tuition""") to ("Education" to "Education")
    )

    private val VPA_CLEAN_REGEX = Regex("""@[a-z0-9._-]+$""", RegexOption.IGNORE_CASE)
    private val NOISE_PREFIX_REGEX = Regex("""(?i)^(?:upi/|vpa\s+|to\s+|at\s+|towards\s+|info:\s*|trf\s+to\s+|paid\s+to\s+|sent\s+to\s+|merchant\s+)""")

    fun normalize(
        rawMerchant: String,
        userOverrides: Map<String, Pair<String, String>> = emptyMap()
    ): Pair<String, String> {
        val cleaned = cleanRawMerchant(rawMerchant)
        val lookupKey = cleaned.lowercase()

        // 1. User-learned merchant rules strictly override built-in rules
        userOverrides[lookupKey]?.let { return it }
        for ((pattern, target) in userOverrides) {
            if (pattern.length >= 3 && lookupKey.contains(pattern)) {
                return target
            }
        }

        // 2. Built-in merchant & category matching
        for ((regex, mapped) in BUILTIN_RULES) {
            if (regex.containsMatchIn(cleaned) || regex.containsMatchIn(rawMerchant)) {
                val display = if (cleaned.length in 3..28) toTitleCase(cleaned) else mapped.first
                return display to mapped.second
            }
        }

        val finalName = if (cleaned.isBlank()) "Unknown Merchant" else toTitleCase(cleaned)
        return finalName to "Uncategorized"
    }

    fun cleanRawMerchant(raw: String): String {
        var s = raw.trim()
        s = NOISE_PREFIX_REGEX.replace(s, "")
        s = VPA_CLEAN_REGEX.replace(s, "")
        s = s.replace(Regex("""[_\.\-]+"""), " ")
        s = s.replace(Regex("""\s{2,}"""), " ").trim()
        return s.take(40)
    }

    private fun toTitleCase(input: String): String =
        input.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                if (word.length <= 3 && word.all { it.isUpperCase() }) word
                else word.lowercase().replaceFirstChar { it.uppercase() }
            }
}
