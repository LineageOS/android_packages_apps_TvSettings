/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.tv.twopanelsettings

import android.content.Context
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.leanback.preference.LeanbackPreferenceFragmentCompat
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceScreen
import com.android.tv.twopanelsettings.slices.HasSliceUri
import com.android.tv.twopanelsettings.slices.InfoFragment
import com.android.tv.twopanelsettings.slices.SlicePreference
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper

/**
 * End-to-end unit test suite for [TwoPanelSettingsFragment].
 *
 * Tests user navigation scenarios on Android TV across remote control D-Pad actions,
 * preview pane rendering, debounce timing, sub-screen transitions, and backstack unwinding.
 */
@RunWith(RobolectricTestRunner::class)
class TwoPanelSettingsFragmentTest {

    private companion object {
        val PANEL_CONTAINER_FRAME_IDS = intArrayOf(
            R.id.frame1, R.id.frame2, R.id.frame3, R.id.frame4, R.id.frame5,
            R.id.frame6, R.id.frame7, R.id.frame8, R.id.frame9, R.id.frame10
        )
    }

    // =====================================================================================
    // TEST FRAGMENTS (Simulating realistic Android TV Settings Screens)
    // =====================================================================================

    /** Simulates a Level-1 Sub-Screen (e.g. Network & Internet settings). */
    class NetworkSettingsSubScreen : LeanbackPreferenceFragmentCompat() {
        lateinit var wifiItem: Preference
        lateinit var advancedNetworkItem: Preference

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            val screen = preferenceManager.createPreferenceScreen(preferenceManager.context)
            wifiItem = Preference(preferenceManager.context).apply {
                key = "wifi_network"
                title = "Home Wi-Fi Network"
            }
            advancedNetworkItem = Preference(preferenceManager.context).apply {
                key = "advanced_network_settings"
                title = "Advanced Network Settings (Level 2)"
                fragment = AdvancedNetworkSettingsSubScreen::class.java.name
            }
            screen.addPreference(wifiItem)
            screen.addPreference(advancedNetworkItem)
            preferenceScreen = screen
        }
    }

    /** Simulates a Level-2 Sub-Screen (e.g. Advanced IP & Proxy configuration). */
    class AdvancedNetworkSettingsSubScreen : LeanbackPreferenceFragmentCompat() {
        lateinit var ipSettingsItem: Preference

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            val screen = preferenceManager.createPreferenceScreen(preferenceManager.context)
            ipSettingsItem = Preference(preferenceManager.context).apply {
                key = "ip_settings"
                title = "Static IP Configuration"
            }
            screen.addPreference(ipSettingsItem)
            preferenceScreen = screen
        }
    }

    /** Simulates a read-only informational detail pane (e.g. HDR display specifications). */
    class DisplaySpecInfoPane : InfoFragment()

    /** Simulates a Slice-based vendor extension setting (e.g. Custom Audio enhancements). */
    class CustomVendorSliceSetting(context: Context, private val sliceUri: String?) :
        SlicePreference(context), HasSliceUri {
        override fun getUri(): String? = sliceUri
        override fun setUri(uri: String?) {}
    }

    /** Root settings menu (Level 0, e.g. Main TV Settings Screen). */
    class MainTvSettingsMenu : LeanbackPreferenceFragmentCompat() {
        lateinit var networkSetting: Preference
        lateinit var bluetoothSetting: Preference
        lateinit var displayInfoSetting: Preference
        lateinit var surroundSoundToggleSwitch: Preference
        lateinit var resolutionListDialogSetting: ListPreference
        lateinit var brokenSliceSetting: CustomVendorSliceSetting

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            val screen = preferenceManager.createPreferenceScreen(preferenceManager.context)

            // 1. Setting leading to Network Sub-screen
            networkSetting = Preference(preferenceManager.context).apply {
                key = "network_settings"
                title = "Network & Internet"
                fragment = NetworkSettingsSubScreen::class.java.name
            }

            // 2. Setting leading to Bluetooth Sub-screen
            bluetoothSetting = Preference(preferenceManager.context).apply {
                key = "bluetooth_settings"
                title = "Remotes & Accessories"
                fragment = AdvancedNetworkSettingsSubScreen::class.java.name
            }

            // 3. Setting with read-only informational detail pane
            displayInfoSetting = Preference(preferenceManager.context).apply {
                key = "display_mode_info"
                title = "Display & Sound Information"
                fragment = DisplaySpecInfoPane::class.java.name
            }

            // 4. Toggle switch setting without a preview pane (e.g. Dolby Surround toggle)
            surroundSoundToggleSwitch = Preference(preferenceManager.context).apply {
                key = "dolby_surround_switch"
                title = "Dolby Audio Format Toggle"
            }

            // 5. List preference that opens a popup selection dialog in the right panel
            resolutionListDialogSetting = ListPreference(preferenceManager.context).apply {
                key = "display_resolution_list"
                title = "Display Resolution Selection"
                entries = arrayOf("Auto (Recommended)", "3840x2160p 60Hz", "1920x1080p 60Hz")
                entryValues = arrayOf("auto", "4k_60", "1080p_60")
            }

            // 6. Slice setting whose background provider is unavailable or returns an invalid URI
            brokenSliceSetting = CustomVendorSliceSetting(preferenceManager.context, "invalid_uri").apply {
                key = "vendor_custom_slice"
                title = "Custom Hardware Control"
                fragment = NetworkSettingsSubScreen::class.java.name
            }

            screen.addPreference(networkSetting)
            screen.addPreference(bluetoothSetting)
            screen.addPreference(displayInfoSetting)
            screen.addPreference(surroundSoundToggleSwitch)
            screen.addPreference(resolutionListDialogSetting)
            screen.addPreference(brokenSliceSetting)
            preferenceScreen = screen
        }
    }

    /** Test host implementation of [TwoPanelSettingsFragment]. */
    class TestTwoPanelSettingsFragment : TwoPanelSettingsFragment() {
        lateinit var mainMenu: MainTvSettingsMenu

        override fun onPreferenceStartInitialScreen() {
            mainMenu = MainTvSettingsMenu()
            startPreferenceFragment(mainMenu)
        }

        override fun onPreferenceStartScreen(
            caller: PreferenceFragmentCompat,
            pref: PreferenceScreen
        ): Boolean = true

        fun getActivePanelIndex(): Int =
            PANEL_CONTAINER_FRAME_IDS.indices.firstOrNull { index ->
                val fragment = childFragmentManager.findFragmentById(PANEL_CONTAINER_FRAME_IDS[index])
                fragment != null && isFragmentInTheMainPanel(fragment)
            } ?: 0

        fun getFragmentInPanel(panelIndex: Int): Fragment? =
            childFragmentManager.findFragmentById(PANEL_CONTAINER_FRAME_IDS[panelIndex])

        public override fun onPreferenceFocused(pref: Preference, panelIndex: Int) {
            super.onPreferenceFocused(pref, panelIndex)
        }
    }

    private lateinit var activity: FragmentActivity
    private lateinit var settingsFragment: TestTwoPanelSettingsFragment

    /**
     * Advances the Robolectric simulated clock by 500ms to allow the multi-stage preview
     * debounce pipeline to completely settle:
     * 1. 100ms: Initial creation delay (PostShowPreviewRunnable).
     * 2. 300ms: Grid view stability / scroll settling delay (PREVIEW_PANEL_STABLE_DELAY_MS).
     * 3. Trailing fragment transaction commits and view lifecycle attachments.
     */
    private fun settlePendingUiTasks() {
        ShadowLooper.idleMainLooper(500, TimeUnit.MILLISECONDS)
        ShadowLooper.idleMainLooper()
    }

    /** Simulates pressing the D-Pad RIGHT button on the TV remote control. */
    private fun pressDpadRight(view: View) {
        view.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
        view.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT))
    }

    @Before
    fun setUp() {
        activity = Robolectric.setupActivity(FragmentActivity::class.java)
        settingsFragment = TestTwoPanelSettingsFragment()
        activity.supportFragmentManager.beginTransaction()
            .add(android.R.id.content, settingsFragment)
            .commitNow()
        settlePendingUiTasks()
    }

    // =====================================================================================
    // 1. INITIAL SCREEN SETUP & STANDARD FOCUS BEHAVIOR
    // =====================================================================================

    @Test
    fun openingSettings_loadsMainMenuInLeftPanel() {
        // When the user first launches Settings, the root menu must appear in the left panel (index 0)
        assertEquals(0, settingsFragment.getActivePanelIndex())
        val leftPanel = settingsFragment.getFragmentInPanel(0)
        assertNotNull(leftPanel)
        assertTrue(leftPanel is MainTvSettingsMenu)
    }

    @Test
    fun movingFocusToSetting_loadsItsPreviewInRightPanel() {
        val mainMenu = settingsFragment.mainMenu

        // User moves D-Pad focus down to "Network & Internet" and waits for preview to settle
        settingsFragment.onPreferenceFocused(mainMenu.networkSetting, 0)
        settlePendingUiTasks()

        // The right preview panel (index 1) should show the Network sub-screen preview
        val rightPanel = settingsFragment.getFragmentInPanel(1)
        assertNotNull(rightPanel)
        assertTrue(rightPanel is NetworkSettingsSubScreen)
    }

    // =====================================================================================
    // 2. NAVIGABLE SUB-SCREEN TRANSITIONS
    // =====================================================================================

    @Test
    fun pressingDpadRight_onNavigableSetting_slidesSubScreenIntoMainView() {
        val mainMenu = settingsFragment.mainMenu

        // User focuses "Network & Internet"
        settingsFragment.onPreferenceFocused(mainMenu.networkSetting, 0)
        settlePendingUiTasks()
        assertTrue(settingsFragment.getFragmentInPanel(1) is NetworkSettingsSubScreen)

        // User presses D-Pad RIGHT on the remote
        pressDpadRight(settingsFragment.requireView())
        settlePendingUiTasks()

        // Screen slides to panel 1: Network sub-screen is now the active main menu
        assertEquals(1, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(1) is NetworkSettingsSubScreen)
    }

    @Test
    fun clickingListPreference_opensDialogOptionsInRightPanel() {
        val mainMenu = settingsFragment.mainMenu

        // User focuses and clicks "Display Resolution Selection" (a ListPreference)
        settingsFragment.onPreferenceFocused(mainMenu.resolutionListDialogSetting, 0)
        val handled = settingsFragment.onPreferenceDisplayDialog(mainMenu, mainMenu.resolutionListDialogSetting)
        assertTrue("Dialog click should be handled by TwoPanelSettings", handled)

        settlePendingUiTasks()

        // The screen advances to panel 1, showing the list dialog with 4K / 1080p options
        assertEquals(1, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(1) is TwoPanelListPreferenceDialogFragment)
    }

    // =====================================================================================
    // 3. PREVENTING BLANK SCREENS & INCORRECT BACK NAVIGATION
    // =====================================================================================

    /**
     * PREVENTS REGRESSION (Blank Screen on D-Pad Right):
     * Previously, pressing DPAD_RIGHT on a toggle switch item (which has no preview pane and
     * holds a DummyFragment) evaluated `!(previewFragment instanceof InfoFragment)` as true,
     * sliding a blank, empty black screen into the main panel.
     */
    @Test
    fun pressingDpadRight_onToggleSwitchWithoutPreview_doesNotSlideBlankScreenIntoView() {
        val mainMenu = settingsFragment.mainMenu

        // User focuses "Dolby Audio Format Toggle" switch (has no preview sub-screen)
        settingsFragment.onPreferenceFocused(mainMenu.surroundSoundToggleSwitch, 0)
        settlePendingUiTasks()
        assertTrue(settingsFragment.getFragmentInPanel(1) is TwoPanelSettingsFragment.DummyFragment)

        // User presses D-Pad RIGHT
        pressDpadRight(settingsFragment.requireView())
        settlePendingUiTasks()

        // Screen must NOT advance into the blank DummyFragment; main panel must stay at index 0
        assertEquals(
            "Screen must stay on left panel when pressing D-pad right on a switch without preview",
            0,
            settingsFragment.getActivePanelIndex()
        )
    }

    /**
     * PREVENTS REGRESSION (Unexpected Back Navigation on Informational Clicks):
     * Previously, clicking an InfoFragment preference (such as Resolution options) executed a
     * duplicate query with mFocusedPreference in navigateToPreviewFragment, destroying the
     * preview pane and triggering unexpected back navigation.
     */
    @Test
    fun clickingSettingWithInfoPreview_updatesInfoTextInRightPane_doesNotNavigateAway() {
        val mainMenu = settingsFragment.mainMenu

        // User focuses and clicks "Display & Sound Information" (has an InfoFragment preview)
        settingsFragment.onPreferenceFocused(mainMenu.displayInfoSetting, 0)
        val handled = settingsFragment.onPreferenceStartFragment(mainMenu, mainMenu.displayInfoSetting)
        assertTrue("Click should be handled without throwing", handled)

        settlePendingUiTasks()

        // Screen must remain at index 0; right pane must display the info fragment text
        assertEquals(0, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(1) is DisplaySpecInfoPane)
    }

    @Test
    fun pressingDpadRight_onInfoSetting_doesNotNavigateToNewScreen() {
        val mainMenu = settingsFragment.mainMenu

        // User focuses an informational item
        settingsFragment.onPreferenceFocused(mainMenu.displayInfoSetting, 0)
        settlePendingUiTasks()
        assertTrue(settingsFragment.getFragmentInPanel(1) is DisplaySpecInfoPane)

        // User presses D-Pad RIGHT
        pressDpadRight(settingsFragment.requireView())
        settlePendingUiTasks()

        // Screen must remain at index 0
        assertEquals(0, settingsFragment.getActivePanelIndex())
    }

    // =====================================================================================
    // 4. RAPID SCROLLING & CLICK RACE CONDITIONS
    // =====================================================================================

    /**
     * PREVENTS REGRESSION (Rapid Focus & Click Race Condition):
     * Previously, rapidly scrolling down and clicking SELECT before the 400ms preview debounce
     * timer finished caused TvSettings to navigate into the PREVIOUSLY focused item's sub-screen
     * (e.g. user scrolled to Bluetooth and clicked, but entered Wi-Fi).
     */
    @Test
    fun rapidDpadScrollAndClick_navigatesToTargetSetting_notPreviousSetting() {
        val mainMenu = settingsFragment.mainMenu

        // 1. User was previously resting on "Network & Internet" (preview is NetworkSettings)
        settingsFragment.onPreferenceFocused(mainMenu.networkSetting, 0)
        settlePendingUiTasks()

        // 2. User rapidly scrolls down to "Remotes & Accessories" (Bluetooth)
        settingsFragment.onPreferenceFocused(mainMenu.bluetoothSetting, 0)

        // 3. User immediately clicks SELECT BEFORE the 400ms preview debounce timer completes
        // (Do NOT advance the looper here to simulate the rapid click race condition)
        val handled = settingsFragment.onPreferenceStartFragment(mainMenu, mainMenu.bluetoothSetting)
        assertTrue("Click should be handled immediately", handled)

        settlePendingUiTasks()

        // 4. User must enter Bluetooth settings (AdvancedNetworkSettingsSubScreen), NOT Network settings
        assertEquals(1, settingsFragment.getActivePanelIndex())
        assertTrue(
            "Screen must navigate to the clicked Bluetooth setting, not the previously focused Network setting",
            settingsFragment.getFragmentInPanel(1) is AdvancedNetworkSettingsSubScreen
        )
    }

    @Test
    fun rapidDpadRight_beforePreviewDebounceCompletes_opensCorrectSubScreen() {
        val mainMenu = settingsFragment.mainMenu

        // User rapidly highlights "Network & Internet" and hits D-Pad RIGHT immediately
        settingsFragment.onPreferenceFocused(mainMenu.networkSetting, 0)
        pressDpadRight(settingsFragment.requireView())
        settlePendingUiTasks()

        // Must synchronously build preview and navigate into Network settings
        assertEquals(1, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(1) is NetworkSettingsSubScreen)
    }

    @Test
    fun rapidTransition_fromSubScreenToInfoSetting_updatesRightPaneWithoutNavigating() {
        val mainMenu = settingsFragment.mainMenu

        // 1. User was resting on "Network & Internet" (right pane has Network sub-screen)
        settingsFragment.onPreferenceFocused(mainMenu.networkSetting, 0)
        settlePendingUiTasks()
        assertTrue(settingsFragment.getFragmentInPanel(1) is NetworkSettingsSubScreen)

        // 2. User rapidly moves focus to "Display Information" and clicks immediately
        settingsFragment.onPreferenceFocused(mainMenu.displayInfoSetting, 0)
        val handled = settingsFragment.onPreferenceStartFragment(mainMenu, mainMenu.displayInfoSetting)
        assertTrue(handled)

        settlePendingUiTasks()

        // Screen must stay at level 0, and right pane must update to DisplaySpecInfoPane
        assertEquals(0, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(1) is DisplaySpecInfoPane)
    }

    // =====================================================================================
    // 5. SLICES & VENDOR EXTENSIONS (FAILURE TOLERANCE)
    // =====================================================================================

    /**
     * PREVENTS CRASHES & BROKEN NAVIGATION ON FAILED SLICE PROVIDERS:
     * If a slice provider is disabled, uninstalled, or returns an invalid URI, clicking
     * the slice preference must be safely consumed without throwing ClassNotFoundException
     * or sliding a blank frame into view.
     */
    @Test
    fun clickingSliceSetting_withBrokenOrMissingProvider_safelyConsumesClickWithoutCrashing() {
        val mainMenu = settingsFragment.mainMenu

        // User focuses a custom vendor slice whose provider is missing or returns an invalid URI
        settingsFragment.onPreferenceFocused(mainMenu.brokenSliceSetting, 0)
        settlePendingUiTasks()

        // Preview should fallback to DummyFragment
        val preview = settingsFragment.getFragmentInPanel(1)
        assertTrue(
            "Invalid slice URI should yield DummyFragment placeholder",
            preview is TwoPanelSettingsFragment.DummyFragment
        )

        // Clicking the broken slice must be safely consumed without crashing or navigating into a blank screen
        val handled = settingsFragment.onPreferenceStartFragment(mainMenu, mainMenu.brokenSliceSetting)
        assertTrue("Click on broken slice should be safely consumed", handled)

        settlePendingUiTasks()

        // Screen must remain at level 0
        assertEquals(0, settingsFragment.getActivePanelIndex())
    }

    // =====================================================================================
    // 6. BACK NAVIGATION & MULTI-LEVEL HIERARCHY CLEANUP
    // =====================================================================================

    @Test
    fun navigatingBack_fromSubScreen_restoresParentMenuAndScrollState() {
        val mainMenu = settingsFragment.mainMenu

        // Navigate Level 0 (Main Menu) -> Level 1 (Network Settings)
        settingsFragment.onPreferenceStartFragment(mainMenu, mainMenu.networkSetting)
        settlePendingUiTasks()
        assertEquals(1, settingsFragment.getActivePanelIndex())

        // User presses BACK on the remote
        settingsFragment.navigateBack()
        settlePendingUiTasks()

        // Screen must return to Level 0, restoring the main menu
        assertEquals(0, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(0) is MainTvSettingsMenu)
    }

    @Test
    fun navigatingThreeLevelsDeep_andBack_cleansUpAllIntermediatePanels() {
        val mainMenu = settingsFragment.mainMenu

        // 1. Enter Level 1 (Network & Internet)
        settingsFragment.onPreferenceStartFragment(mainMenu, mainMenu.networkSetting)
        settlePendingUiTasks()
        assertEquals(1, settingsFragment.getActivePanelIndex())
        val networkScreen = settingsFragment.getFragmentInPanel(1) as NetworkSettingsSubScreen

        // 2. Enter Level 2 (Advanced Network Settings)
        settingsFragment.onPreferenceStartFragment(networkScreen, networkScreen.advancedNetworkItem)
        settlePendingUiTasks()
        assertEquals(2, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(2) is AdvancedNetworkSettingsSubScreen)

        // 3. Press BACK: returns to Level 1 (Network & Internet)
        settingsFragment.navigateBack()
        settlePendingUiTasks()
        assertEquals(1, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(1) is NetworkSettingsSubScreen)

        // 4. Press BACK again: returns to Level 0 (Main Menu)
        settingsFragment.navigateBack()
        settlePendingUiTasks()
        assertEquals(0, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(0) is MainTvSettingsMenu)
    }

    /**
     * PREVENTS REGRESSION (Scope Leak across panel depths):
     * Previously, mCurrentPreviewPreference was not reset when moving deeper or going back,
     * causing references to preferences from child levels to survive and block fresh preview
     * loading upon returning to the parent menu.
     */
    @Test
    fun returningToParentMenu_resetsPreviewState_soNewSelectionsLoadCleanly() {
        val mainMenu = settingsFragment.mainMenu

        // 1. Enter Level 1
        settingsFragment.onPreferenceStartFragment(mainMenu, mainMenu.networkSetting)
        settlePendingUiTasks()
        val networkScreen = settingsFragment.getFragmentInPanel(1) as NetworkSettingsSubScreen

        // 2. Highlight an item inside Level 1
        settingsFragment.onPreferenceFocused(networkScreen.wifiItem, 1)
        settlePendingUiTasks()

        // 3. Return to Level 0
        settingsFragment.navigateBack()
        settlePendingUiTasks()
        assertEquals(0, settingsFragment.getActivePanelIndex())

        // 4. Focus a different item in Level 0 ("Remotes & Accessories"): must cleanly load its preview
        settingsFragment.onPreferenceFocused(mainMenu.bluetoothSetting, 0)
        settlePendingUiTasks()

        assertTrue(
            "Preview should cleanly display Bluetooth preview after returning to main menu",
            settingsFragment.getFragmentInPanel(1) is AdvancedNetworkSettingsSubScreen
        )
    }

    // =====================================================================================
    // 7. COMPREHENSIVE END-TO-END REMOTE NAVIGATION SEQUENCE
    // =====================================================================================

    @Test
    fun continuousRemoteControlNavigationSequence_maintainsConsistentUiAcrossAllActions() {
        val mainMenu = settingsFragment.mainMenu

        // Step 1: Initial screen
        assertEquals(0, settingsFragment.getActivePanelIndex())

        // Step 2: Highlight "Network & Internet" and wait for preview
        settingsFragment.onPreferenceFocused(mainMenu.networkSetting, 0)
        settlePendingUiTasks()
        assertEquals(0, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(1) is NetworkSettingsSubScreen)

        // Step 3: Rapidly highlight "Display Information" and click immediately
        settingsFragment.onPreferenceFocused(mainMenu.bluetoothSetting, 0)
        settingsFragment.onPreferenceFocused(mainMenu.displayInfoSetting, 0)
        val infoHandled = settingsFragment.onPreferenceStartFragment(mainMenu, mainMenu.displayInfoSetting)
        assertTrue(infoHandled)
        settlePendingUiTasks()
        assertEquals(0, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(1) is DisplaySpecInfoPane)

        // Step 4: Highlight Dolby switch and press D-Pad RIGHT (must not slide blank screen)
        settingsFragment.onPreferenceFocused(mainMenu.surroundSoundToggleSwitch, 0)
        settlePendingUiTasks()
        assertTrue(settingsFragment.getFragmentInPanel(1) is TwoPanelSettingsFragment.DummyFragment)
        pressDpadRight(settingsFragment.requireView())
        settlePendingUiTasks()
        assertEquals(0, settingsFragment.getActivePanelIndex())

        // Step 5: Highlight "Network & Internet" and click rapidly before debounce -> enters Level 1
        settingsFragment.onPreferenceFocused(mainMenu.networkSetting, 0)
        val networkClickHandled = settingsFragment.onPreferenceStartFragment(mainMenu, mainMenu.networkSetting)
        assertTrue(networkClickHandled)
        settlePendingUiTasks()
        assertEquals(1, settingsFragment.getActivePanelIndex())
        val networkScreen = settingsFragment.getFragmentInPanel(1) as NetworkSettingsSubScreen

        // Step 6: Highlight "Advanced Network Settings" and click rapidly -> enters Level 2
        settingsFragment.onPreferenceFocused(networkScreen.advancedNetworkItem, 1)
        val advancedClickHandled = settingsFragment.onPreferenceStartFragment(networkScreen, networkScreen.advancedNetworkItem)
        assertTrue(advancedClickHandled)
        settlePendingUiTasks()
        assertEquals(2, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(2) is AdvancedNetworkSettingsSubScreen)

        // Step 7: Press BACK -> Level 1
        settingsFragment.navigateBack()
        settlePendingUiTasks()
        assertEquals(1, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(1) is NetworkSettingsSubScreen)

        // Step 8: Press BACK -> Level 0
        settingsFragment.navigateBack()
        settlePendingUiTasks()
        assertEquals(0, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(0) is MainTvSettingsMenu)

        // Step 9: Verify main menu preview updates normally after returning
        settingsFragment.onPreferenceFocused(mainMenu.bluetoothSetting, 0)
        settlePendingUiTasks()
        assertEquals(0, settingsFragment.getActivePanelIndex())
        assertTrue(settingsFragment.getFragmentInPanel(1) is AdvancedNetworkSettingsSubScreen)
    }

    @Test
    fun focusingInfoFragmentPreference_pressingBack_thenPressingForward_doesNotPromoteInfoFragmentToMainPanel() {
        val mainMenu = settingsFragment.mainMenu

        // 1. Enter Level 1 sub-screen ("Network & Internet")
        settingsFragment.onPreferenceFocused(mainMenu.networkSetting, 0)
        settingsFragment.onPreferenceStartFragment(mainMenu, mainMenu.networkSetting)
        settlePendingUiTasks()
        assertEquals(1, settingsFragment.getActivePanelIndex())

        // 2. Press BACK to return to root Level 0
        settingsFragment.navigateBack()
        settlePendingUiTasks()
        assertEquals(0, settingsFragment.getActivePanelIndex())

        // 3. Focus on "Display Information" which attaches an InfoFragment preview (DisplaySpecInfoPane)
        settingsFragment.onPreferenceFocused(mainMenu.displayInfoSetting, 0)
        settlePendingUiTasks()
        assertEquals(0, settingsFragment.getActivePanelIndex())
        assertTrue(
            "Preview should show InfoFragment in right panel",
            settingsFragment.getFragmentInPanel(1) is DisplaySpecInfoPane
        )

        // 4. Press D-Pad RIGHT (forward navigation)
        pressDpadRight(settingsFragment.requireView())
        settlePendingUiTasks()

        // 5. Assert that InfoFragment was NOT promoted to become the main panel (panel index remains 0)
        assertEquals(
            "InfoFragment should never be promoted to become the main panel on forward navigation",
            0,
            settingsFragment.getActivePanelIndex()
        )
        assertTrue(
            "Main panel must remain the MainTvSettingsMenu",
            settingsFragment.getFragmentInPanel(0) is MainTvSettingsMenu
        )
    }
}
