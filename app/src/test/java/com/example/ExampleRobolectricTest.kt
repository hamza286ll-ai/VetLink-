package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
    composeTestRule.onNodeWithTag("nav_provider_verification").assertExists().performClick()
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
}
