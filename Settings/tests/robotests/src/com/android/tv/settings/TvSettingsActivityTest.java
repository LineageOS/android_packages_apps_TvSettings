/*
 * Copyright (C) 2025 The Android Open Source Project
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
package com.android.tv.settings;

import static com.google.common.truth.Truth.assertThat;

import android.content.Intent;
import android.view.KeyEvent;
import androidx.fragment.app.Fragment;
import com.android.tv.settings.accessibility.AccessibilityTimeoutFragment;
import com.android.tv.settings.util.DirectOpenable;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLog;
import org.robolectric.shadows.androidx.fragment.FragmentController;

@RunWith(RobolectricTestRunner.class)
public class TvSettingsActivityTest {

  @Test
  public void testBackKey_upWithoutDown_ignored() {
    ActivityController<TestActivity> controller = Robolectric.buildActivity(TestActivity.class);
    TestActivity activity = controller.create().start().resume().get();

    // Send UP without preceding DOWN
    boolean handled =
        activity.onKeyUp(
            KeyEvent.KEYCODE_BACK, new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));

    // Our logic returns TRUE when ignoring the event
    assertThat(handled).isTrue();

    // Verify Log warning
    assertThat(
            ShadowLog.getLogsForTag("TvSettingsActivity").stream()
                .anyMatch(log -> log.msg.contains("Ignore back key up event")))
        .isTrue();
  }

  @Test
  public void testBackKey_downThenUp_processed() {
    ActivityController<TestActivity> controller = Robolectric.buildActivity(TestActivity.class);
    TestActivity activity = controller.create().start().resume().get();

    // Send DOWN
    activity.onKeyDown(
        KeyEvent.KEYCODE_BACK, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));

    // Send UP
    activity.onKeyUp(
        KeyEvent.KEYCODE_BACK, new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));

    // Verify Log warning is NOT present (meaning we passed through the check)
    assertThat(
            ShadowLog.getLogsForTag("TvSettingsActivity").stream()
                .anyMatch(log -> log.msg.contains("Ignore back key up event")))
        .isFalse();
  }

  @Test
  public void testAccessibilityTimeoutValue_withBidiMarkers_parsesCleanly() {
    String bidiWrappedValue = "\u200E\u200F0\u200E";
    int parsed = Integer.parseInt(bidiWrappedValue.replaceAll("[^0-9]", ""));
    assertThat(parsed).isEqualTo(0);
  }

  @Test
  @Config(qualifiers = "ar")
  public void testAccessibilityTimeoutFragment_withRtlLocale_shouldNotThrowNumberFormatException() {
    FragmentController.of(new AccessibilityTimeoutFragment()).create().start().resume();
  }

  @Test
  public void testDirectOpen_invalidFragment_logsErrorAndFallsBackToDefault() {
    Intent intent = new Intent();
    String invalidFragment = "com.android.tv.settings.NonExistentFragment";
    intent.putExtra(TvSettingsActivity.EXTRA_SHOW_FRAGMENT, invalidFragment);

    ActivityController<TestActivity> controller =
        Robolectric.buildActivity(TestActivity.class, intent);
    TestActivity activity = controller.create().start().resume().get();

    assertThat(
            ShadowLog.getLogsForTag("TvSettingsActivity").stream()
                .anyMatch(
                    log ->
                        log.msg.contains("Unsupported activity / fragment name combo")
                            && log.msg.contains(invalidFragment)))
        .isTrue();
  }

  @Test
  public void testDirectOpen_unannotatedFragment_logsErrorAndFallsBackToDefault() {
    Intent intent = new Intent();
    String unannotatedFragment = NonDirectOpenableTestFragment.class.getName();
    intent.putExtra(TvSettingsActivity.EXTRA_SHOW_FRAGMENT, unannotatedFragment);

    ActivityController<TestActivity> controller =
        Robolectric.buildActivity(TestActivity.class, intent);
    TestActivity activity = controller.create().start().resume().get();

    assertThat(
            ShadowLog.getLogsForTag("TvSettingsActivity").stream()
                .anyMatch(
                    log ->
                        log.msg.contains("Unsupported activity / fragment name combo")
                            && log.msg.contains(unannotatedFragment)))
        .isTrue();
  }

  @Test
  public void testDirectOpen_annotatedFragment_doesNotLogUnsupportedError() {
    Intent intent = new Intent();
    String annotatedFragment = DirectOpenableTestFragment.class.getName();
    intent.putExtra(TvSettingsActivity.EXTRA_SHOW_FRAGMENT, annotatedFragment);

    ActivityController<TestActivity> controller =
        Robolectric.buildActivity(TestActivity.class, intent);
    TestActivity activity = controller.create().start().resume().get();

    assertThat(
            ShadowLog.getLogsForTag("TvSettingsActivity").stream()
                .anyMatch(log -> log.msg.contains("Unsupported activity / fragment name combo")))
        .isFalse();
  }

  @DirectOpenable
  public static class DirectOpenableTestFragment extends Fragment {}

  public static class NonDirectOpenableTestFragment extends Fragment {}

  private static class TestActivity extends TvSettingsActivity {
    @Override
    protected Fragment createSettingsFragment() {
      return new Fragment();
    }
  }
}
