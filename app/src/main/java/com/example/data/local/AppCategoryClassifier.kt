package com.example.data.local

import android.app.Notification

object AppCategoryClassifier {

    const val ID_SOCIAL = "social"
    const val ID_COMMUNICATION = "communication"
    const val ID_ENTERTAINMENT = "entertainment"
    const val ID_PRODUCTIVITY = "productivity"
    const val ID_SHOPPING = "shopping"
    const val ID_FINANCE = "finance"
    const val ID_SYSTEM = "system"
    const val ID_OTHER = "other"

    val defaultCategories: List<AppCategoryEntity> = listOf(
        AppCategoryEntity(
            id = ID_SOCIAL,
            name = "Social",
            iconKey = "social",
            colorHex = 0xFF38BDF8L,
            sortOrder = 0,
            isSystemDefault = true
        ),
        AppCategoryEntity(
            id = ID_COMMUNICATION,
            name = "Communication",
            iconKey = "chat",
            colorHex = 0xFF34D399L,
            sortOrder = 1,
            isSystemDefault = true
        ),
        AppCategoryEntity(
            id = ID_ENTERTAINMENT,
            name = "Entertainment",
            iconKey = "play",
            colorHex = 0xFFA78BFAL,
            sortOrder = 2,
            isSystemDefault = true
        ),
        AppCategoryEntity(
            id = ID_PRODUCTIVITY,
            name = "Productivity",
            iconKey = "work",
            colorHex = 0xFF818CF8L,
            sortOrder = 3,
            isSystemDefault = true
        ),
        AppCategoryEntity(
            id = ID_SHOPPING,
            name = "Shopping",
            iconKey = "bag",
            colorHex = 0xFFF59E0BL,
            sortOrder = 4,
            isSystemDefault = true
        ),
        AppCategoryEntity(
            id = ID_FINANCE,
            name = "Finance",
            iconKey = "wallet",
            colorHex = 0xFF10B981L,
            sortOrder = 5,
            isSystemDefault = true
        ),
        AppCategoryEntity(
            id = ID_SYSTEM,
            name = "System",
            iconKey = "settings",
            colorHex = 0xFF94A3B8L,
            sortOrder = 6,
            isSystemDefault = true
        ),
        AppCategoryEntity(
            id = ID_OTHER,
            name = "Other",
            iconKey = "folder",
            colorHex = 0xFFF5C451L,
            sortOrder = 7,
            isSystemDefault = true
        )
    )

    private val socialPackages = setOf(
        "com.facebook.orca",
        "com.facebook.mlite",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "com.imo.android.imoim",
        "com.imo.android.imoimhd",
        "com.imo.android.imoimlite",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.instagram.android",
        "com.instagram.barcelona",
        "com.snapchat.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.twitter.android",
        "com.reddit.frontpage",
        "com.pinterest",
        "com.linkedin.android"
    )

    private val communicationPackages = setOf(
        "org.telegram.messenger",
        "org.telegram.plus",
        "org.thunderdog.challegram",
        "org.thoughtcrime.securesms",
        "com.viber.voip",
        "com.discord",
        "com.Slack",
        "com.microsoft.teams",
        "us.zoom.videomeetings",
        "com.google.android.apps.meetings",
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.google.android.dialer",
        "com.android.dialer",
        "com.google.android.gm",
        "com.microsoft.office.outlook",
        "com.yahoo.mobile.client.android.mail",
        "jp.naver.line.android",
        "com.tencent.mm",
        "com.skype.raider"
    )

    private val entertainmentKeywords = listOf(
        "youtube", "spotify", "netflix", "disney", "twitch", "soundcloud",
        "music", "video", "player", "vlc", "mxtech", "tiktok", "primevideo",
        "hulu", "crunchyroll", "pubg", "garena", "supercell", "roblox", "minecraft"
    )

    private val productivityKeywords = listOf(
        "calendar", "docs", "sheets", "slides", "drive", "keep", "notion",
        "trello", "todoist", "asana", "evernote", "onenote", "office",
        "acrobat", "pdf", "notes", "clock", "alarm", "files", "documents"
    )

    private val shoppingKeywords = listOf(
        "amazon", "daraz", "flipkart", "aliexpress", "ebay", "shopee",
        "shein", "foodpanda", "ubereats", "etsy", "walmart", "temu", "chaldal"
    )

    private val financeKeywords = listOf(
        "bkash", "nagad", "rocket", "upay", "paypal", "wise", "revolut",
        "wallet", "paisa", "paytm", "phonepe", "bank", "credit", "finance",
        "binance", "coinbase", "stripe"
    )

    private val systemPrefixes = listOf(
        "android",
        "com.android.",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.transsion.",
        "com.infinix.",
        "com.mediatek.",
        "com.qualcomm.",
        "com.example"
    )

    fun classifyPackage(
        packageName: String,
        appName: String = "",
        androidCategory: String = ""
    ): String {
        val pkg = packageName.lowercase().trim()
        val label = appName.lowercase().trim()
        val cat = androidCategory.lowercase().trim()

        if (pkg in socialPackages ||
            pkg.contains("imoim") ||
            pkg.contains("facebook.orca") ||
            pkg.contains("whatsapp") ||
            pkg.contains("instagram") ||
            pkg.contains("facebook.katana")
        ) {
            return ID_SOCIAL
        }

        if (pkg in communicationPackages ||
            pkg.contains("telegram") ||
            pkg.contains("viber") ||
            pkg.contains("discord") ||
            pkg.contains("messaging") ||
            pkg.contains("dialer") ||
            pkg.contains("mail")
        ) {
            return ID_COMMUNICATION
        }

        if (systemPrefixes.any { pkg == it || pkg.startsWith(it) }) {
            return ID_SYSTEM
        }

        if (financeKeywords.any { pkg.contains(it) || label.contains(it) }) {
            return ID_FINANCE
        }

        if (shoppingKeywords.any { pkg.contains(it) || label.contains(it) }) {
            return ID_SHOPPING
        }

        if (entertainmentKeywords.any { pkg.contains(it) || label.contains(it) }) {
            return ID_ENTERTAINMENT
        }

        if (productivityKeywords.any { pkg.contains(it) || label.contains(it) }) {
            return ID_PRODUCTIVITY
        }

        if (cat == Notification.CATEGORY_SOCIAL) return ID_SOCIAL
        if (cat == Notification.CATEGORY_MESSAGE ||
            cat == Notification.CATEGORY_EMAIL ||
            cat == Notification.CATEGORY_CALL
        ) {
            return ID_COMMUNICATION
        }
        if (cat == Notification.CATEGORY_SYSTEM ||
            cat == Notification.CATEGORY_SERVICE ||
            cat == Notification.CATEGORY_ERROR ||
            cat == Notification.CATEGORY_PROGRESS
        ) {
            return ID_SYSTEM
        }

        return ID_OTHER
    }

    fun isMessagingOrSocialPackage(
        packageName: String,
        androidCategory: String = ""
    ): Boolean {
        val cat = androidCategory.lowercase().trim()
        if (cat == Notification.CATEGORY_MESSAGE ||
            cat == Notification.CATEGORY_SOCIAL ||
            cat == Notification.CATEGORY_EMAIL ||
            cat == Notification.CATEGORY_CALL
        ) {
            return true
        }
        val pkg = packageName.lowercase().trim()
        return pkg in socialPackages ||
            pkg in communicationPackages ||
            pkg.contains("imo") ||
            pkg.contains("whatsapp") ||
            pkg.contains("orca") ||
            pkg.contains("telegram") ||
            pkg.contains("viber") ||
            pkg.contains("discord") ||
            pkg.contains("messaging") ||
            pkg.contains("sms") ||
            pkg.contains("chat")
    }
}
