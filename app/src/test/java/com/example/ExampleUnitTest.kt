package com.example

import com.example.data.analytics.AnalyticsTimeRange
import com.example.data.analytics.NotificationAnalyticsEngine
import com.example.data.backup.AppCategoryAssignmentBackupDto
import com.example.data.backup.AppCategoryBackupDto
import com.example.data.backup.EagleCardBackupDto
import com.example.data.backup.ExcludedAppBackupDto
import com.example.data.backup.NotificationBackupDto
import com.example.data.backup.ThemeCustomizationBackupDto
import com.example.data.backup.VaultSnapshotPayload
import com.example.data.local.AnalyticsRecordTuple
import com.example.data.local.AppCategoryAssignmentEntity
import com.example.data.local.AppCategoryClassifier
import com.example.data.local.MessagingMessageSample
import com.example.data.local.NotificationEntity
import com.example.data.local.NotificationMetadataExtractor
import com.example.security.VaultCrypto
import com.example.ui.viewmodel.VaultViewModel
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class ExampleUnitTest {

  @Test
  fun encryptAndDecryptVaultSnapshotRoundTrip() {
    val plaintext = "{\"schemaVersion\":1,\"sourceDevice\":\"Infinix Hot 40 Pro\"}".toByteArray(Charsets.UTF_8)
    val passphrase = "strong-vault-passphrase"
    val encrypted = VaultCrypto.encryptSnapshot(plaintext, passphrase)
    assertTrue(VaultCrypto.isEncryptedVaultPayload(encrypted))
    val decrypted = VaultCrypto.decryptSnapshot(encrypted, passphrase)
    assertEquals(String(plaintext, Charsets.UTF_8), String(decrypted, Charsets.UTF_8))
  }

  @Test
  fun snapshotJsonAndEncryptedRoundTripPreservesStarredAndExcluded() {
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val adapter = moshi.adapter(VaultSnapshotPayload::class.java)
    val payload = VaultSnapshotPayload(
      exportedAt = 1732521600000L,
      sourceDevice = "Infinix Hot 40 Pro",
      notifications = listOf(
        NotificationBackupDto(
          notificationKey = "0|com.whatsapp|1|null|100",
          packageName = "com.whatsapp",
          appName = "WhatsApp",
          title = "Alex",
          body = "See you at 7pm",
          postedAt = 1732521500000L,
          isStarred = true,
          isRedacted = false,
          contentHash = VaultCrypto.computeContentHash("com.whatsapp", "Alex", "See you at 7pm", 1732521500000L),
          deviceLabel = "Infinix Hot 40 Pro"
        )
      ),
      excludedApps = listOf(
        ExcludedAppBackupDto(
          packageName = "com.android.systemui",
          appName = "System UI",
          excludedAt = 1732521000000L
        )
      )
    )

    val jsonBytes = adapter.toJson(payload).toByteArray(Charsets.UTF_8)
    val encrypted = VaultCrypto.encryptSnapshot(jsonBytes, "eagle-mira-2026")
    val decrypted = VaultCrypto.decryptSnapshot(encrypted, "eagle-mira-2026")
    val restored = adapter.fromJson(decrypted.toString(Charsets.UTF_8))

    assertNotNull(restored)
    assertEquals("Infinix Hot 40 Pro", restored?.sourceDevice)
    assertEquals(1, restored?.notifications?.size)
    assertTrue(restored?.notifications?.first()?.isStarred == true)
    assertEquals(1, restored?.excludedApps?.size)
  }

  @Test
  fun otpRedactionMasksVerificationCodes() {
    val result = VaultCrypto.redactSensitiveContent("Your verification code is 482910. Do not share.")
    assertTrue(result.wasRedacted)
    assertFalse(result.text.contains("482910"))
    assertTrue(result.text.contains("••••••"))
  }

  @Test
  fun computeContentHashIsDeterministic() {
    val h1 = VaultCrypto.computeContentHash("com.test", "Title", "Body", 1700000000L)
    val h2 = VaultCrypto.computeContentHash("com.test", "Title", "Body", 1700000000L)
    assertEquals(64, h1.length)
    assertEquals(h1, h2)
  }

  @Test
  fun groupFeedEntitiesPartitionsTodayYesterdayAndEarlierWithPreformattedLabels() {
    val now = System.currentTimeMillis()
    val todayItem = NotificationEntity(
      id = 1L,
      notificationKey = "k1",
      packageName = "com.whatsapp",
      appName = "WhatsApp",
      title = "Recent ping",
      body = "Hello",
      postedAt = now - 15_000L,
      contentHash = "h1"
    )
    val yesterdayItem = NotificationEntity(
      id = 2L,
      notificationKey = "k2",
      packageName = "com.google.android.gm",
      appName = "Gmail",
      title = "Yesterday mail",
      body = "Summary",
      postedAt = now - TimeUnit.DAYS.toMillis(1),
      contentHash = "h2"
    )
    val earlierItem = NotificationEntity(
      id = 3L,
      notificationKey = "k3",
      packageName = "com.Slack",
      appName = "Slack",
      title = "Older thread",
      body = "Archive",
      postedAt = now - TimeUnit.DAYS.toMillis(4),
      contentHash = "h3"
    )

    val groups = VaultViewModel.groupFeedEntities(listOf(todayItem, yesterdayItem, earlierItem))
    assertEquals(listOf("Today", "Yesterday", "Earlier"), groups.map { it.label })
    assertEquals("Just now", groups[0].items.first().relativeTimeLabel)
    assertTrue(groups[0].items.first().fullDateTimeLabel.isNotBlank())
    assertTrue(groups[1].items.first().relativeTimeLabel.isNotBlank())
    assertTrue(groups[2].items.first().relativeTimeLabel.isNotBlank())
  }

  @Test
  fun groupFeedEntitiesHandlesLargeHistoryEfficiently() {
    val now = System.currentTimeMillis()
    val entities = (0 until 2000).map { index ->
      NotificationEntity(
        id = index.toLong() + 1L,
        notificationKey = "key_$index",
        packageName = if (index % 2 == 0) "com.whatsapp" else "com.google.android.gm",
        appName = if (index % 2 == 0) "WhatsApp" else "Gmail",
        title = "Alert #$index",
        body = "Notification payload $index",
        postedAt = now - (index.toLong() * TimeUnit.MINUTES.toMillis(5)),
        contentHash = "hash_$index"
      )
    }

    val groups = VaultViewModel.groupFeedEntities(entities)
    assertTrue(groups.isNotEmpty())
    assertEquals(2000, groups.sumOf { it.items.size })
    assertEquals("Today", groups.first().label)
  }

  @Test
  fun notificationBackupPayloadNeverIncludesPrivateImagePaths() {
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val adapter = moshi.adapter(VaultSnapshotPayload::class.java)
    val payload = VaultSnapshotPayload(
      exportedAt = 1732521600000L,
      sourceDevice = "Infinix Hot 40 Pro",
      notifications = listOf(
        NotificationBackupDto(
          notificationKey = "0|com.whatsapp|99|null|100",
          packageName = "com.whatsapp",
          appName = "WhatsApp",
          title = "Photo",
          body = "Photo received",
          postedAt = 1732521500000L,
          contentHash = "hash99"
        )
      ),
      excludedApps = emptyList()
    )
    val json = adapter.toJson(payload)
    assertFalse(json.contains("privateImagePath"))
    assertFalse(json.contains("private_media"))
  }

  @Test
  fun privacyDefaultsProtectPrivateMediaAndOutsideOverlayByDefault() {
    val defaults = com.example.data.preferences.PrivacySettings()
    assertTrue(defaults.inAppAnimationsEnabled)
    assertFalse(defaults.outsideGlassBannerEnabled)
    assertTrue(defaults.screenPrivacyEnabled)

    val entity = NotificationEntity(
      notificationKey = "k",
      packageName = "com.example",
      appName = "App",
      title = "Title",
      body = "Body",
      postedAt = 1000L,
      contentHash = "h"
    )
    assertFalse(entity.hasImageAttachment)
    assertEquals(null, entity.privateImagePath)
    assertFalse(defaults.eagleNotificationCard.enabled)
    assertFalse(defaults.eagleNotificationCard.showPrivatePreview)
  }

  @Test
  fun appCategoryClassifierRoutesSocialAndCoreAppsCorrectly() {
    assertEquals(AppCategoryClassifier.ID_SOCIAL, AppCategoryClassifier.classifyPackage("com.facebook.orca", "Messenger"))
    assertEquals(AppCategoryClassifier.ID_SOCIAL, AppCategoryClassifier.classifyPackage("com.whatsapp", "WhatsApp"))
    assertEquals(AppCategoryClassifier.ID_SOCIAL, AppCategoryClassifier.classifyPackage("com.imo.android.imoim", "imo"))
    assertEquals(AppCategoryClassifier.ID_SOCIAL, AppCategoryClassifier.classifyPackage("com.facebook.katana", "Facebook"))
    assertEquals(AppCategoryClassifier.ID_SOCIAL, AppCategoryClassifier.classifyPackage("com.instagram.android", "Instagram"))

    assertEquals(AppCategoryClassifier.ID_COMMUNICATION, AppCategoryClassifier.classifyPackage("org.telegram.messenger", "Telegram"))
    assertEquals(AppCategoryClassifier.ID_COMMUNICATION, AppCategoryClassifier.classifyPackage("com.google.android.gm", "Gmail"))
    assertEquals(AppCategoryClassifier.ID_FINANCE, AppCategoryClassifier.classifyPackage("com.bKash.customerapp", "bKash"))
    assertEquals(AppCategoryClassifier.ID_SHOPPING, AppCategoryClassifier.classifyPackage("com.daraz.android", "Daraz"))
    assertEquals(AppCategoryClassifier.ID_ENTERTAINMENT, AppCategoryClassifier.classifyPackage("com.google.android.youtube", "YouTube"))
    assertEquals(AppCategoryClassifier.ID_SYSTEM, AppCategoryClassifier.classifyPackage("com.android.systemui", "System UI"))
  }

  @Test
  fun conversationExtractorGroupsSameSenderAndSeparatesMixedSendersWithHonestFallback() {
    // 1. Mira sends multiple messages -> same conversationId, clean trailing counts
    val mira1 = NotificationMetadataExtractor.extractFromMetadata(
      packageName = "com.facebook.orca",
      appName = "Messenger",
      androidCategory = "msg",
      rawTitle = "Mira",
      rawBody = "Hey, reached home?",
      rawSubText = "",
      conversationTitleExtra = "",
      isGroupExtra = false,
      shortcutId = "",
      groupKey = "",
      peopleNames = emptyList(),
      messagingMessages = emptyList(),
      postTime = 1000L
    ).single()

    val mira2 = NotificationMetadataExtractor.extractFromMetadata(
      packageName = "com.facebook.orca",
      appName = "Messenger",
      androidCategory = "msg",
      rawTitle = "Mira (3 new messages)",
      rawBody = "Call me when free",
      rawSubText = "",
      conversationTitleExtra = "",
      isGroupExtra = false,
      shortcutId = "",
      groupKey = "",
      peopleNames = emptyList(),
      messagingMessages = emptyList(),
      postTime = 2000L
    ).single()

    val rahim = NotificationMetadataExtractor.extractFromMetadata(
      packageName = "com.facebook.orca",
      appName = "Messenger",
      androidCategory = "msg",
      rawTitle = "Rahim",
      rawBody = "Meeting at 5",
      rawSubText = "",
      conversationTitleExtra = "",
      isGroupExtra = false,
      shortcutId = "",
      groupKey = "",
      peopleNames = emptyList(),
      messagingMessages = emptyList(),
      postTime = 3000L
    ).single()

    assertEquals(mira1.conversationId, mira2.conversationId)
    assertEquals("Mira", mira2.conversationTitle)
    assertTrue(mira1.conversationId != rahim.conversationId)

    // 2. Multi-sender MessagingStyle bundle separates Rahim and Karim accurately
    val bundled = NotificationMetadataExtractor.extractFromMetadata(
      packageName = "com.whatsapp",
      appName = "WhatsApp",
      androidCategory = "msg",
      rawTitle = "2 new messages",
      rawBody = "",
      rawSubText = "",
      conversationTitleExtra = "",
      isGroupExtra = false,
      shortcutId = "shared_summary",
      groupKey = "",
      peopleNames = emptyList(),
      messagingMessages = listOf(
        MessagingMessageSample("Rahim", "rk1", "On the way", 4000L),
        MessagingMessageSample("Karim", "kk2", "Send location", 4500L)
      ),
      postTime = 4500L
    )
    assertEquals(2, bundled.size)
    assertEquals("Rahim", bundled[0].conversationTitle)
    assertEquals("Karim", bundled[1].conversationTitle)
    assertTrue(bundled[0].conversationId != bundled[1].conversationId)

    // 3. Generic unidentifiable count falls back to Unknown Sender without inventing names
    val generic = NotificationMetadataExtractor.extractFromMetadata(
      packageName = "com.whatsapp",
      appName = "WhatsApp",
      androidCategory = "msg",
      rawTitle = "4 new messages",
      rawBody = "Checking for new messages",
      rawSubText = "",
      conversationTitleExtra = "",
      isGroupExtra = false,
      shortcutId = "",
      groupKey = "",
      peopleNames = emptyList(),
      messagingMessages = emptyList(),
      postTime = 5000L
    ).single()
    assertEquals(NotificationMetadataExtractor.UNKNOWN_SENDER_LABEL, generic.conversationTitle)
    assertTrue(generic.conversationId.startsWith("unknown:"))
  }

  @Test
  fun backupSchemaV1ImportsCleanlyAndV2RoundTripsCategoriesAndStudioConfig() {
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val adapter = moshi.adapter(VaultSnapshotPayload::class.java)

    // Simulate legacy v1 backup JSON without schemaVersion/categories/theme fields
    val legacyV1Json = """
      {
        "exportedAt": 1700000000000,
        "sourceDevice": "Old Phone",
        "notifications": [
          {
            "notificationKey": "0|com.whatsapp|1|null|0",
            "packageName": "com.whatsapp",
            "appName": "WhatsApp",
            "title": "Mira",
            "body": "Legacy ping",
            "postedAt": 1700000000000,
            "contentHash": "abc123"
          }
        ],
        "excludedApps": []
      }
    """.trimIndent()

    val decodedV1 = adapter.fromJson(legacyV1Json)
    assertNotNull(decodedV1)
    assertEquals(1, decodedV1?.notifications?.size)
    assertTrue(decodedV1?.categories.orEmpty().isEmpty())

    // V2 round-trip
    val v2Payload = VaultSnapshotPayload(
      schemaVersion = 2,
      exportedAt = 1732521600000L,
      sourceDevice = "Infinix Hot 40 Pro",
      notifications = listOf(
        NotificationBackupDto(
          notificationKey = "k_v2",
          packageName = "com.facebook.orca",
          appName = "Messenger",
          title = "Mira",
          body = "Hello v2",
          postedAt = 1732521500000L,
          contentHash = "hash_v2",
          senderName = "Mira",
          conversationId = "snd:com.facebook.orca:mira",
          conversationTitle = "Mira"
        )
      ),
      categories = listOf(
        AppCategoryBackupDto(
          id = "custom_vip",
          name = "VIP Contacts",
          iconKey = "custom",
          colorHex = 0xFF38BDF8L,
          sortOrder = 8,
          isSystemDefault = false
        )
      ),
      categoryAssignments = listOf(
        AppCategoryAssignmentBackupDto(
          packageName = "com.facebook.orca",
          categoryId = "custom_vip",
          isManualOverride = true,
          updatedAt = 1732521500000L
        )
      ),
      themeCustomization = ThemeCustomizationBackupDto(
        themeMode = "LIGHT",
        fontChoice = "outfit",
        cardCornerRadiusDp = 28
      ),
      eagleNotificationCard = EagleCardBackupDto(
        enabled = true,
        eaglePosition = "right",
        cardSize = "expanded",
        selectedAppPackages = listOf("com.facebook.orca", "com.whatsapp")
      )
    )

    val v2Json = adapter.toJson(v2Payload)
    val decodedV2 = adapter.fromJson(v2Json)
    assertNotNull(decodedV2)
    assertEquals(2, decodedV2?.schemaVersion)
    assertEquals("VIP Contacts", decodedV2?.categories?.firstOrNull()?.name)
    assertEquals("custom_vip", decodedV2?.categoryAssignments?.firstOrNull()?.categoryId)
    assertEquals("outfit", decodedV2?.themeCustomization?.fontChoice)
    assertEquals("right", decodedV2?.eagleNotificationCard?.eaglePosition)
    assertFalse(v2Json.contains("customWallpaperPath"))
  }

  @Test
  fun analyticsEngineComputesRangesCategoriesTopAppsAndExcludesUnknownSenders() {
    val now = 1_800_000_000_000L
    val records = listOf(
      AnalyticsRecordTuple(
        packageName = "com.whatsapp",
        appName = "WhatsApp",
        senderName = "Mira",
        conversationId = "snd:com.whatsapp:mira",
        conversationTitle = "Mira",
        postedAt = now - TimeUnit.HOURS.toMillis(2),
        isStarred = true,
        isRedacted = false
      ),
      AnalyticsRecordTuple(
        packageName = "com.whatsapp",
        appName = "WhatsApp",
        senderName = "Mira",
        conversationId = "snd:com.whatsapp:mira",
        conversationTitle = "Mira",
        postedAt = now - TimeUnit.HOURS.toMillis(3),
        isStarred = false,
        isRedacted = false
      ),
      AnalyticsRecordTuple(
        packageName = "com.facebook.orca",
        appName = "Messenger",
        senderName = "",
        conversationId = "unknown:com.facebook.orca",
        conversationTitle = NotificationMetadataExtractor.UNKNOWN_SENDER_LABEL,
        postedAt = now - TimeUnit.DAYS.toMillis(3),
        isStarred = false,
        isRedacted = true
      ),
      AnalyticsRecordTuple(
        packageName = "com.bKash.customerapp",
        appName = "bKash",
        senderName = "OTP Alert",
        conversationId = "topic:com.bKash.customerapp:otp",
        conversationTitle = "OTP Alert",
        postedAt = now - TimeUnit.DAYS.toMillis(15),
        isStarred = false,
        isRedacted = true
      )
    )

    val daily = NotificationAnalyticsEngine.compute(
      records = records,
      categories = AppCategoryClassifier.defaultCategories,
      assignments = emptyList(),
      timeRange = AnalyticsTimeRange.DAILY,
      nowMs = now
    )
    assertEquals(2, daily.totalNotifications)
    assertEquals(1, daily.starredCount)
    assertEquals(6, daily.timeBuckets.size)
    assertEquals("Mira", daily.topSenders.single().senderOrConversationName)

    val weekly = NotificationAnalyticsEngine.compute(
      records = records,
      categories = AppCategoryClassifier.defaultCategories,
      assignments = emptyList(),
      timeRange = AnalyticsTimeRange.WEEKLY,
      nowMs = now
    )
    assertEquals(3, weekly.totalNotifications)
    assertEquals(7, weekly.timeBuckets.size)
    // Unknown Sender is excluded from ranked identifiable senders
    assertEquals(1, weekly.topSenders.size)

    val monthly = NotificationAnalyticsEngine.compute(
      records = records,
      categories = AppCategoryClassifier.defaultCategories,
      assignments = listOf(
        AppCategoryAssignmentEntity("com.bKash.customerapp", AppCategoryClassifier.ID_FINANCE, true, now)
      ),
      timeRange = AnalyticsTimeRange.MONTHLY,
      nowMs = now
    )
    assertEquals(4, monthly.totalNotifications)
    assertEquals(2, monthly.redactedCount)
    assertEquals(AppCategoryClassifier.ID_SOCIAL, monthly.categoryBreakdown.first().categoryId)
    assertTrue(monthly.categoryBreakdown.any { it.categoryId == AppCategoryClassifier.ID_FINANCE })
  }
}
