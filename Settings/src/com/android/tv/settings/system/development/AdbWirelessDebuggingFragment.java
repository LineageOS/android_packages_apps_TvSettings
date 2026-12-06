/*
 * Copyright (C) 2022 The Android Open Source Project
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

package com.android.tv.settings.system.development;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.debug.AdbManager;
import android.debug.FingerprintAndPairDevice;
import android.debug.IAdbManager;
import android.debug.PairDevice;
import android.graphics.drawable.Drawable;
import android.icu.text.MessageFormat;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.NetworkRequest;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Keep;
import androidx.leanback.widget.GuidanceStylist;
import androidx.leanback.widget.GuidedAction;
import androidx.leanback.widget.GuidedActionsStylist;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;

import com.android.settingslib.development.AdbUtils;
import com.android.tv.settings.R;
import com.android.tv.settings.RadioPreference;
import com.android.tv.settings.SettingsPreferenceFragment;
import com.android.tv.settings.widget.SettingsGuidedStepFragment;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fragment shown when clicking in the "Wireless Debugging" preference in
 * the developer options.
 */
@Keep
public class AdbWirelessDebuggingFragment extends SettingsPreferenceFragment {
    private static final String TAG = AdbWirelessDebuggingFragment.class.getSimpleName();

    private static final String PREF_KEY_ADB_WIRELESS_SELECTION_OPTION =
            "adb_wireless_selection_option";
    private static final String PREF_KEY_ADB_WIRELESS_SELECTION_DISABLE =
            "adb_wireless_selection_disable";
    private static final String PREF_KEY_ADB_WIRELESS_SELECTION_ENABLE =
            "adb_wireless_selection_enable";
    private static final String PREF_KEY_ADB_CODE_PAIRING = "adb_pair_method_code_pref";
    private static final String PREF_KEY_ADB_DEVICE_NAME = "adb_device_name_pref";
    private static final String PREF_KEY_ADB_ADDR = "adb_addr_pref";
    private static final String PREF_KEY_PAIRED_DEVICES_CATEGORY = "adb_paired_devices_category";

    private IAdbManager mAdbManager;
    private ContentObserver mToggleContentObserver;
    private ConnectivityManager mConnectivityManager;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private IntentFilter mIntentFilter;

    private PreferenceCategory mAdbWirelessSelectionOption;
    private RadioPreference mAdbWirelessSelectionDisable;
    private RadioPreference mAdbWirelessSelectionEnable;
    private Preference mCodePairingPreference;
    private Preference mDeviceNamePreference;
    private Preference mDeviceAddrPreference;
    private PreferenceCategory mPairedDevicesCategory;

    private final WifiNetworkCallback mWifiNetworkCallback = new WifiNetworkCallback();

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (AdbManager.WIRELESS_DEBUG_PAIRED_DEVICES_ACTION.equals(action)) {
                Map<String, PairDevice> newPairedDevicesList =
                        (HashMap<String, PairDevice>) intent.getSerializableExtra(
                                AdbManager.WIRELESS_DEVICES_EXTRA);
                updatePairedDevicePreferences(newPairedDevicesList);
            } else if (AdbManager.WIRELESS_DEBUG_STATE_CHANGED_ACTION.equals(action)) {
                int status = intent.getIntExtra(AdbManager.WIRELESS_STATUS_EXTRA,
                        AdbManager.WIRELESS_STATUS_DISCONNECTED);
                if (status == AdbManager.WIRELESS_STATUS_CONNECTED
                        || status == AdbManager.WIRELESS_STATUS_DISCONNECTED) {
                    updatePreferenceState();
                }
            }
        }
    };

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(getPreferenceScreenResId(), null);

        addPreferences();
        showBlankPreferences();

        mAdbManager = IAdbManager.Stub.asInterface(ServiceManager.getService(
                Context.ADB_SERVICE));
        mToggleContentObserver = new ContentObserver(new Handler(Looper.myLooper())) {
            @Override
            public void onChange(boolean selfChange, Uri uri) {
                updatePreferenceState();
            }
        };

        mConnectivityManager = getContext().getSystemService(ConnectivityManager.class);

        mIntentFilter = new IntentFilter(AdbManager.WIRELESS_DEBUG_PAIRED_DEVICES_ACTION);
        mIntentFilter.addAction(AdbManager.WIRELESS_DEBUG_STATE_CHANGED_ACTION);

        updatePreferenceState();
    }

    @Override
    public void onResume() {
        super.onResume();
        getContext().getContentResolver().registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ADB_WIFI_ENABLED),
                false,
                mToggleContentObserver);
        mConnectivityManager.registerNetworkCallback(
                new NetworkRequest.Builder()
                        .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                        .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
                        .build(),
                mWifiNetworkCallback);
        getActivity().registerReceiver(mReceiver, mIntentFilter);
    }

    @Override
    public void onPause() {
        super.onPause();
        getContext().getContentResolver().unregisterContentObserver(mToggleContentObserver);
        mConnectivityManager.unregisterNetworkCallback(mWifiNetworkCallback);
        getActivity().unregisterReceiver(mReceiver);
    }

    private int getPreferenceScreenResId() {
        return R.xml.adb_wireless_settings;
    }

    private void addPreferences() {
        mAdbWirelessSelectionOption = findPreference(PREF_KEY_ADB_WIRELESS_SELECTION_OPTION);
        mAdbWirelessSelectionDisable = findPreference(PREF_KEY_ADB_WIRELESS_SELECTION_DISABLE);
        mAdbWirelessSelectionEnable = findPreference(PREF_KEY_ADB_WIRELESS_SELECTION_ENABLE);
        mCodePairingPreference = findPreference(PREF_KEY_ADB_CODE_PAIRING);
        mDeviceNamePreference = findPreference(PREF_KEY_ADB_DEVICE_NAME);
        mDeviceAddrPreference = findPreference(PREF_KEY_ADB_ADDR);
        mPairedDevicesCategory = findPreference(PREF_KEY_PAIRED_DEVICES_CATEGORY);
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        switch (preference.getKey()) {
            case PREF_KEY_ADB_WIRELESS_SELECTION_ENABLE:
                setWirelessDebuggingRadioButtonEnabled(true);
                Settings.Global.putInt(getContext().getContentResolver(),
                        Settings.Global.ADB_WIFI_ENABLED,
                        1);
                break;
            case PREF_KEY_ADB_WIRELESS_SELECTION_DISABLE:
                setWirelessDebuggingRadioButtonEnabled(false);
                Settings.Global.putInt(getContext().getContentResolver(),
                        Settings.Global.ADB_WIFI_ENABLED,
                        0);
                break;
        }
        return super.onPreferenceTreeClick(preference);
    }

    private void updatePreferenceState() {
        boolean enabled = Settings.Global.getInt(getContext().getContentResolver(),
                Settings.Global.ADB_WIFI_ENABLED, 1) != 0;

        if (!enabled) {
            showOffMessage();
            return;
        }

        showDebuggingPreferences();
        try {
            FingerprintAndPairDevice[] newList = mAdbManager.getPairedDevices();
            Map<String, PairDevice> newMap = new HashMap<>();
            for (FingerprintAndPairDevice pair : newList) {
                newMap.put(pair.keyFingerprint, pair.device);
            }
            updatePairedDevicePreferences(newMap);
            int connectionPort = AdbUtils.getAdbWirelessPort(mAdbManager);
            Log.i(TAG, "updatePreferenceState(): connect_port=" + connectionPort);
            mCodePairingPreference.setEnabled(connectionPort > 0);
        } catch (RemoteException e) {
            Log.e(TAG, "Unable to request the paired list for Adb wireless");
        }
        updateAdbDeviceAddressPreference();
    }

    private void showBlankPreferences() {
        if (mAdbWirelessSelectionOption != null) {
            mAdbWirelessSelectionOption.setVisible(false);
        }
        if (mCodePairingPreference != null) {
            mCodePairingPreference.setVisible(false);
        }
        if (mDeviceNamePreference != null) {
            mDeviceNamePreference.setVisible(false);
        }
        if (mDeviceAddrPreference != null) {
            mDeviceAddrPreference.setVisible(false);
        }
        if (mPairedDevicesCategory != null) {
            mPairedDevicesCategory.setVisible(false);
        }
    }

    private void showOffMessage() {
        setWirelessDebuggingRadioButtonEnabled(false);
        if (mAdbWirelessSelectionOption != null) {
            mAdbWirelessSelectionOption.setVisible(true);
        }
        if (mCodePairingPreference != null) {
            mCodePairingPreference.setVisible(false);
        }
        if (mDeviceNamePreference != null) {
            mDeviceNamePreference.setVisible(false);
        }
        if (mDeviceAddrPreference != null) {
            mDeviceAddrPreference.setVisible(false);
        }
        if (mPairedDevicesCategory != null) {
            mPairedDevicesCategory.setVisible(false);
        }
    }

    private void showDebuggingPreferences() {
        setWirelessDebuggingRadioButtonEnabled(true);
        if (mAdbWirelessSelectionOption != null) {
            mAdbWirelessSelectionOption.setVisible(true);
        }
        if (mCodePairingPreference != null) {
            mCodePairingPreference.setVisible(true);
        }
        if (mDeviceNamePreference != null) {
            mDeviceNamePreference.setSummary(getDeviceName());
            mDeviceNamePreference.setVisible(true);
        }
        if (mDeviceAddrPreference != null) {
            mDeviceAddrPreference.setVisible(true);
        }
        if (mPairedDevicesCategory != null) {
            mPairedDevicesCategory.setVisible(true);
        }
    }

    private void setWirelessDebuggingRadioButtonEnabled(boolean enabled) {
        if (mAdbWirelessSelectionEnable != null) {
            mAdbWirelessSelectionEnable.setChecked(enabled);
        }
        if (mAdbWirelessSelectionDisable != null) {
            mAdbWirelessSelectionDisable.setChecked(!enabled);
        }
    }

    private void updatePairedDevicePreferences(Map<String, PairDevice> newList) {
        if (newList == null) {
            mPairedDevicesCategory.removeAll();
            return;
        }
        for (int i = 0; i < mPairedDevicesCategory.getPreferenceCount(); i++) {
            AdbPairedDevicePreference p =
                    (AdbPairedDevicePreference) mPairedDevicesCategory.getPreference(i);
            // Remove any devices no longer on the newList
            if (!newList.containsKey(p.getKey())) {
                mPairedDevicesCategory.removePreference(p);
            } else {
                // It is in the newList. Just update the PairDevice value
                p.setPairedDevice(newList.get(p.getKey()));
                p.refresh();
            }
        }
        // Add new devices if any.
        for (Map.Entry<String, PairDevice> entry :
                newList.entrySet()) {
            if (mPairedDevicesCategory.findPreference(entry.getKey()) == null) {
                AdbPairedDevicePreference p =
                        new AdbPairedDevicePreference(entry.getValue(),
                                mPairedDevicesCategory.getContext());
                p.setKey(entry.getKey());
                mPairedDevicesCategory.addPreference(p);
            }
        }
    }

    private void updateAdbDeviceAddressPreference() {
        if (mDeviceAddrPreference == null) {
            return;
        }

        List<AdbUtils.AdbWirelessAddressInfo> addressesInfo = getDeviceAddressesInfo();
        int port = AdbUtils.getAdbWirelessPort(mAdbManager);

        if (addressesInfo.isEmpty()) {
            mDeviceAddrPreference.setSummary(
                    R.string.adb_wireless_unavailable_disconnected);
            mDeviceAddrPreference.setEnabled(false);
            return;
        }

        if (port <= 0) {
            mDeviceAddrPreference.setSummary(
                    R.string.adb_wireless_unavailable_not_allowed);
            mDeviceAddrPreference.setEnabled(false);
            return;
        }

        mDeviceAddrPreference.setEnabled(true);
        String firstAddressWithPort = AdbUtils.formatAddressAndPort(
                addressesInfo.get(0).address, port);

        if (addressesInfo.size() == 1) {
            mDeviceAddrPreference.setSummary(firstAddressWithPort);
            return;
        }

        Map<String, Object> arguments = new HashMap<>();
        arguments.put("count", addressesInfo.size() - 1);
        arguments.put("first_address", firstAddressWithPort);
        mDeviceAddrPreference.setSummary(MessageFormat.format(getContext().getString(
                                R.string.adb_wireless_device_addresses_summary_more), arguments));
    }

    private String getDeviceName() {
        String deviceName = Settings.Global.getString(getContext().getContentResolver(),
                Settings.Global.DEVICE_NAME);
        if (deviceName == null) {
            deviceName = Build.MODEL;
        }
        return deviceName;
    }

    private List<AdbUtils.AdbWirelessAddressInfo> getDeviceAddressesInfo() {
        return AdbUtils.getDeviceAddressesInfo(mAdbManager,
                mConnectivityManager.getLinkProperties(
                        mConnectivityManager.getActiveNetwork()));
    }

    public abstract static class AdbWirelessGuidedStepFragment extends SettingsGuidedStepFragment {
        protected LinearLayout mDeviceAddressesContainer;
        protected IAdbManager mAdbManager;
        protected ImageView mIconView;
        private ConnectivityManager mConnectivityManager;

        @Override
        public void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            mConnectivityManager = getContext().getSystemService(ConnectivityManager.class);
            mAdbManager = IAdbManager.Stub.asInterface(ServiceManager.getService(
                    Context.ADB_SERVICE));
        }

        @Override
        public GuidanceStylist.Guidance onCreateGuidance(Bundle savedInstanceState) {
            Drawable networkIcon;
            if (isWifiNetwork()) {
                networkIcon = getContext().getDrawable(R.drawable.ic_adb_wifi_132dp);
            } else {
                networkIcon = getContext().getDrawable(R.drawable.ic_adb_ethernet_132dp);
            }
            return new GuidanceStylist.Guidance(
                    getGuidanceTitle(),
                    null,
                    null,
                    networkIcon
            );
        }

        protected abstract String getGuidanceTitle();

        @Override
        public void onCreateActions(List<GuidedAction> actions,
                Bundle savedInstanceState) {
            actions.add(new GuidedAction.Builder(getContext())
                    .build());
        }

        @Override
        public GuidanceStylist onCreateGuidanceStylist() {
            return new GuidanceStylist() {
                @Override
                public View onCreateView(LayoutInflater inflater, ViewGroup container,
                        Guidance guidance) {
                    View view = super.onCreateView(inflater, container, guidance);
                    mIconView = getIconView();
                    return view;
                }
            };
        }

        protected void updateDeviceAddressesContainer() {
            if (mDeviceAddressesContainer == null) {
                return;
            }

            mDeviceAddressesContainer.removeAllViews();
            int port = getPort();
            if (port <= 0) {
                return;
            }

            List<AdbUtils.AdbWirelessAddressInfo> addressesInfo =
                    AdbUtils.getDeviceAddressesInfo(mAdbManager,
                            mConnectivityManager.getLinkProperties(
                                    mConnectivityManager.getActiveNetwork()));
            for (AdbUtils.AdbWirelessAddressInfo info : addressesInfo) {
                TextView labelTv = new TextView(getContext());
                labelTv.setTextAppearance(R.style.adb_wireless_item_content);
                labelTv.setPadding(0, getContext().getResources().getDimensionPixelSize(
                        R.dimen.lb_content_fragment_delimiter_padding), 0, 0);
                labelTv.setText(AdbUtils.getAddressTypeTitle(info.type));
                mDeviceAddressesContainer.addView(labelTv);

                TextView addressTv = new TextView(getContext());
                addressTv.setTextAppearance(R.style.adb_wireless_item_label);
                addressTv.setText(AdbUtils.formatAddressAndPort(info.address, port));
                mDeviceAddressesContainer.addView(addressTv);
            }
        }

        protected abstract int getPort();

        protected boolean isWifiNetwork() {
            NetworkInfo activeNetworkInfo = mConnectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected()
                    && ConnectivityManager.TYPE_ETHERNET != activeNetworkInfo.getType();
        }
    }

    /**
     * Fragment for showing the device addresses and adb wireless tls port.
     */
    @Keep
    public static class AdbDeviceAddressListFragment extends AdbWirelessGuidedStepFragment {

        @Override
        protected String getGuidanceTitle() {
            return getString(R.string.adb_wireless_device_addresses_title);
        }

        @Override
        protected int getPort() {
            return AdbUtils.getAdbWirelessPort(mAdbManager);
        }

        @Override
        public GuidedActionsStylist onCreateActionsStylist() {
            return new GuidedActionsStylist() {
                @Override
                public int onProvideItemLayoutId() {
                    return R.layout.adb_device_address_list_action;
                }

                @Override
                public ViewHolder onCreateViewHolder(ViewGroup parent) {
                    ViewHolder viewHolder = super.onCreateViewHolder(parent);
                    mDeviceAddressesContainer =
                            viewHolder.itemView.findViewById(R.id.device_addresses_container);

                    updateDeviceAddressesContainer();

                    return viewHolder;
                }
            };
        }
    }

    private class WifiNetworkCallback extends ConnectivityManager.NetworkCallback {
        @Override
        public void onAvailable(Network network) {
            super.onAvailable(network);
            mHandler.post(() -> updatePreferenceState());
        }

        @Override
        public void onLost(Network network) {
            super.onLost(network);
            mHandler.post(() -> updatePreferenceState());
        }
    }

    /**
     * Fragment for showing the pairing code and IP address & port to pair the device
     */
    @Keep
    public static class PairingCodeFragment extends AdbWirelessGuidedStepFragment {
        private String mPairingCode;
        private int mPort;

        private TextView mPairingCodeTitleTextView;
        private TextView mPairingCodeTextView;
        private TextView mDeviceAddressPortTitleTextView;

        private IntentFilter mIntentFilter;

        private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (AdbManager.WIRELESS_DEBUG_PAIRING_RESULT_ACTION.equals(action)) {
                    Integer res = intent.getIntExtra(
                            AdbManager.WIRELESS_STATUS_EXTRA,
                            AdbManager.WIRELESS_STATUS_FAIL);

                    if (res.equals(AdbManager.WIRELESS_STATUS_PAIRING_CODE)) {
                        String pairingCode = intent.getStringExtra(
                                AdbManager.WIRELESS_PAIRING_CODE_EXTRA);
                        Log.d(TAG, "Received 6 digit pairing code: " + pairingCode);
                        mPairingCode = pairingCode;
                        refresh();
                    } else if (res.equals(AdbManager.WIRELESS_STATUS_CONNECTED)) {
                        int port = intent.getIntExtra(AdbManager.WIRELESS_DEBUG_PORT_EXTRA, 0);
                        Log.i(TAG, "Got pairing code port=" + port);
                        mPort = port;
                        refresh();
                    }
                }
            }
        };

        @Override
        public void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            mIntentFilter = new IntentFilter(AdbManager.WIRELESS_DEBUG_PAIRING_RESULT_ACTION);
        }

        @Override
        public void onResume() {
            super.onResume();
            getActivity().registerReceiver(mReceiver, mIntentFilter);
            try {
                mAdbManager.enablePairingByPairingCode();
            } catch (RemoteException e) {
                Log.e(TAG, "Unable to enable pairing");
            }
        }

        @Override
        public void onPause() {
            super.onPause();
            getActivity().unregisterReceiver(mReceiver);
            try {
                mAdbManager.disablePairing();
            } catch (RemoteException e) {
                Log.e(TAG, "Unable to disable pairing");
            }
        }

        @Override
        protected String getGuidanceTitle() {
            return getString(R.string.adb_pairing_device_dialog_title);
        }

        @Override
        protected int getPort() {
            return mPort;
        }

        @Override
        public GuidedActionsStylist onCreateActionsStylist() {
            return new GuidedActionsStylist() {
                @Override
                public int onProvideItemLayoutId() {
                    return R.layout.pairing_code_guided_action;
                }

                @Override
                public ViewHolder onCreateViewHolder(ViewGroup parent) {
                    ViewHolder viewHolder = super.onCreateViewHolder(parent);
                    mPairingCodeTitleTextView =
                            viewHolder.itemView.findViewById(R.id.pairing_code_title);
                    mPairingCodeTextView =
                            viewHolder.itemView.findViewById(R.id.pairing_code);
                    mDeviceAddressPortTitleTextView =
                            viewHolder.itemView.findViewById(R.id.device_address_port_title);
                    mDeviceAddressesContainer =
                            viewHolder.itemView.findViewById(R.id.device_addresses_container);

                    if (mPairingCodeTitleTextView != null) {
                        mPairingCodeTitleTextView.setText(isWifiNetwork()
                                ? R.string.adb_pairing_device_dialog_pairing_code_label
                                : R.string.adb_pairing_device_dialog_ethernet_pairing_code_label);
                    }
                    if (mPairingCodeTextView != null) {
                        mPairingCodeTextView.setText(mPairingCode);
                    }
                    if (mDeviceAddressPortTitleTextView != null) {
                        mDeviceAddressPortTitleTextView.setText(
                                R.string.adb_wireless_device_addresses_title
                        );
                    }

                    updateDeviceAddressesContainer();

                    return viewHolder;
                }
            };
        }

        private void refresh() {
            boolean isWifiNetwork = isWifiNetwork();

            if (mIconView != null) {
                mIconView.setImageDrawable(isWifiNetwork
                        ? getContext().getDrawable(R.drawable.ic_adb_wifi_132dp)
                        : getContext().getDrawable(R.drawable.ic_adb_ethernet_132dp));
            }

            if (mPairingCodeTitleTextView != null) {
                mPairingCodeTitleTextView.setText(isWifiNetwork
                        ? R.string.adb_pairing_device_dialog_pairing_code_label
                        : R.string.adb_pairing_device_dialog_ethernet_pairing_code_label);
            }
            if (mPairingCodeTextView != null) {
                mPairingCodeTextView.setText(mPairingCode);
            }

            updateDeviceAddressesContainer();
        }
    }
}
