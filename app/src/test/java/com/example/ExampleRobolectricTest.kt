package com.example

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `launcher icon loads and home renders`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher))
    composeTestRule.onNodeWithTag("hero_search_button").assertExists()
    composeTestRule.onNodeWithTag("hero_use_location_button").assertExists()
  }

  @Test
  fun `notification helper icon and channel work`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_notification_vetlink))
    com.example.ui.util.VetLinkNotificationHelper.ensureNotificationChannel(context)
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    assertNotNull(manager.getNotificationChannel(com.example.ui.util.VetLinkNotificationHelper.CHANNEL_ID_NEARBY_ALERTS))
  }

  @Test
  fun `menu exposes provider verification screen`() {
    composeTestRule.onNodeWithTag("header_menu_button").performClick()
    composeTestRule.onNodeWithTag("nav_provider_verification")
      .performScrollTo()
      .assertExists()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("verify_type_pharmacy_card").assertExists().performClick()
    composeTestRule.onNodeWithTag("verification_submit_button").assertExists()
  }

  @Test
  fun `menu exposes route tracking screen`() {
    composeTestRule.onNodeWithTag("header_menu_button").performClick()
    composeTestRule.onNodeWithTag("nav_route_tracking")
      .performScrollTo()
      .assertExists()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tracking_mode_satellite_button").assertExists()
    composeTestRule.onNodeWithTag("tracking_mode_osm_button").assertExists()
    composeTestRule.onNodeWithTag("tracking_mode_offline_button").assertExists().performClick()
    composeTestRule.onNodeWithTag("route_map_container").assertExists()
    composeTestRule.onNodeWithTag("tracking_play_pause_button").assertExists()
  }

  @Test
  fun `menu exposes vet availability screen`() {
    composeTestRule.onNodeWithTag("header_menu_button").performClick()
    composeTestRule.onNodeWithTag("nav_vet_availability")
      .performScrollTo()
      .assertExists()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("avail_google_sign_in_button").assertExists()
  }

  @Test
  fun `directory exposes schedule for later button`() {
    composeTestRule.onNodeWithTag("hero_search_button")
      .performScrollTo()
      .assertExists()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("directory_schedule_later_button")
      .performScrollTo()
      .assertExists()
  }

  @Test
  fun `bottom navigation switches screens and locality strip exposes Khartoum State localities`() {
    composeTestRule.onNodeWithTag("bottom_nav_home").assertExists()
    composeTestRule.onNodeWithTag("bottom_nav_availability").assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("avail_google_sign_in_button").assertExists()

    composeTestRule.onNodeWithTag("bottom_nav_home").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hero_region_picker").assertExists()
    assertTrue(
      com.example.ui.model.khartoumStateLocalities.containsAll(
        listOf("الخرطوم", "أم درمان", "بحري", "شرق النيل", "كرري", "أمبدة", "جبل أولياء"),
      ),
    )
    composeTestRule.onNodeWithTag("bottom_nav_directory").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("directory_search_input").assertExists()
    composeTestRule.onNodeWithTag("bottom_nav_tracking").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tracking_play_pause_button").assertExists()
  }

  @Test
  fun `payments appear only after confirming vet is en route`() {
    composeTestRule.onNodeWithTag("bottom_nav_payments").assertDoesNotExist()
    composeTestRule.onNodeWithTag("bottom_nav_tracking").assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("payments_unlocked_section").assertDoesNotExist()
    composeTestRule.onNodeWithTag("confirm_vet_en_route_button")
      .performScrollTo()
      .assertExists()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("payments_unlocked_section").assertExists()
    composeTestRule.onNodeWithTag("open_payments_after_confirm_button")
      .performScrollTo()
      .assertExists()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("payments_screen").assertExists()
    val expectedNumbers = listOf(
      "07030004638998",
      "14031532700001",
      "15000061854018",
      "15019072401128",
      "24165219900001",
    )
    val actualNumbers = com.example.ui.model.vetPaymentAccounts.map { it.accountNumber }
    assertTrue("Expected exact 5 payment account numbers", actualNumbers == expectedNumbers)
    val soonNames = com.example.ui.model.comingSoonPaymentMethods.map { it.providerName }
    assertTrue("Expected Bankak and Fawry coming soon", soonNames == listOf("بنكك", "فوري"))
  }

  @Test
  fun `service tier selector reveals emergency dispatch button when emergency is chosen`() {
    composeTestRule.onNodeWithTag("bottom_nav_directory").assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("service_tier_consultation").assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("emergency_dispatch_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("service_tier_routine").performScrollTo().assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("emergency_dispatch_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("service_tier_emergency").performScrollTo().assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("emergency_dispatch_button").performScrollTo().assertExists()
  }

  @Test
  fun `online consultation note appears when consultation tier is selected`() {
    composeTestRule.onNodeWithTag("bottom_nav_directory").assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("service_tier_consultation").performScrollTo().assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("online_consultation_note").performScrollTo().assertExists()
  }

  @Test
  fun `route tracking map expands to fullscreen and closes cleanly`() {
    composeTestRule.onNodeWithTag("bottom_nav_tracking").assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("map_expand_button").performScrollTo().assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("fullscreen_map_dialog").assertExists()
    composeTestRule.onNodeWithTag("map_collapse_button").assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("fullscreen_map_dialog").assertDoesNotExist()
  }

  @Test
  fun `menu exposes owner animal profile and checkups screen`() {
    composeTestRule.onNodeWithTag("header_menu_button").performClick()
    composeTestRule.onNodeWithTag("nav_my_animals")
      .performScrollTo()
      .assertExists()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("animal_profile_screen").assertExists()
    composeTestRule.onNodeWithTag("animals_google_sign_in_button").assertExists()
  }

  @Test
  fun `footer privacy policy link opens article and returns home`() {
    val verticalScroll = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    composeTestRule.onNode(verticalScroll)
      .performScrollToNode(hasTestTag("footer_privacy_policy_link"))
    composeTestRule.onNodeWithTag("footer_privacy_policy_link")
      .assertExists()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("privacy_policy_screen").assertExists()
    composeTestRule.onNode(verticalScroll)
      .performScrollToNode(hasTestTag("privacy_back_home_button"))
    composeTestRule.onNodeWithTag("privacy_back_home_button")
      .assertExists()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hero_search_button").assertExists()
  }

  @Test
  fun `menu exposes privacy policy screen`() {
    composeTestRule.onNodeWithTag("header_menu_button").performClick()
    composeTestRule.onNodeWithTag("nav_privacy_policy")
      .performScrollTo()
      .assertExists()
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("privacy_policy_screen").assertExists()
  }

  @Test
  fun `language toggle switches between arabic and english and persists`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val verticalScroll = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    try {
      composeTestRule.onNodeWithTag("language_toggle_button").assertExists().performClick()
      composeTestRule.waitForIdle()
      assertTrue(
        "Expected English language persisted",
        com.example.ui.util.VetLinkLanguagePrefs.load(context) == com.example.ui.util.AppLanguage.EN,
      )
      composeTestRule.onNodeWithTag("hero_search_button")
        .assertTextContains("Search Now")
      composeTestRule.onNode(verticalScroll)
        .performScrollToNode(hasTestTag("footer_privacy_policy_link"))
      composeTestRule.onNodeWithTag("footer_privacy_policy_link")
        .assertExists()
        .assertTextContains("Privacy Policy")
      composeTestRule.onNodeWithTag("language_toggle_button").performClick()
      composeTestRule.waitForIdle()
      assertTrue(
        "Expected Arabic language persisted after toggle back",
        com.example.ui.util.VetLinkLanguagePrefs.load(context) == com.example.ui.util.AppLanguage.AR,
      )
      composeTestRule.onNodeWithTag("footer_privacy_policy_link")
        .assertTextContains("سياسة الخصوصية")
    } finally {
      com.example.ui.util.VetLinkLanguagePrefs.save(context, com.example.ui.util.AppLanguage.AR)
    }
  }

  @Test
  fun `google sign in button is accessible from header account screen menu and home`() {
    val verticalScroll = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    // Home screen banner
    composeTestRule.onNode(verticalScroll)
      .performScrollToNode(hasTestTag("home_google_sign_in_button"))
    composeTestRule.onNodeWithTag("home_google_sign_in_button").assertExists()

    // Header account button -> Account screen Google Sign-In button
    composeTestRule.onNodeWithTag("header_account_button").assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("access_google_sign_in_button")
      .performScrollTo()
      .assertExists()

    // Navigation menu sheet Google Sign-In button
    composeTestRule.onNodeWithTag("header_menu_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_google_sign_in_button")
      .performScrollTo()
      .assertExists()
  }

  @Test
  fun `default_web_client_id resolves in default and localized contexts`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val resIdDefault = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    val localized = com.example.ui.util.buildLocalizedContext(context, com.example.ui.util.AppLanguage.EN).first
    val resIdLocalized = localized.resources.getIdentifier("default_web_client_id", "string", localized.packageName)
    val directId = R.string.default_web_client_id
    val reflectedId = runCatching {
      Class.forName("com.example.R\$string").getField("default_web_client_id").getInt(null)
    }.getOrDefault(0)
    assertTrue(
      "resIdDefault=$resIdDefault resIdLocalized=$resIdLocalized directId=$directId reflectedId=$reflectedId pkg=${context.packageName}",
      resIdDefault != 0 && resIdLocalized != 0 && reflectedId != 0,
    )
  }
}
