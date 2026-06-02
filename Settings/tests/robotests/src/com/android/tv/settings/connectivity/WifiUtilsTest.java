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

package com.android.tv.settings.connectivity;

import static com.google.common.truth.Truth.assertThat;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

@RunWith(RobolectricTestRunner.class)
public class WifiUtilsTest {

    @Test
    public void testTruncateIpAddress_nullInput() {
        assertThat(WifiUtils.truncateIpAddress(null)).isNull();
    }

    @Test
    public void testTruncateIpAddress_shortInput() {
        assertThat(WifiUtils.truncateIpAddress("192.168.1.1").toString()).isEqualTo("192.168.1.1");
    }

    @Test
    public void testTruncateIpAddress_longInput() {
        String longIp = "192.168.1.1 2001:0db8:85a3:0000:0000:8a2e:0370:7334";
        assertThat(WifiUtils.truncateIpAddress(longIp).toString()).isEqualTo("192.168.1.1 ...");
    }
}
