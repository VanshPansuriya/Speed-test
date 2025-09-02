package com.speedtracker.app.model;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.telephony.TelephonyManager;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

public class NetworkStatus {
    private String networkType;
    private String networkName;
    private String ipAddress;
    private String signalStrength;
    private boolean isConnected;
    private String carrierName;
    private String ssid;
    private int frequency;
    private int linkSpeed;
    private String dnsServers;

    public NetworkStatus(Context context) {
        updateNetworkInfo(context);
    }

    public void updateNetworkInfo(Context context) {
        ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Network network = connectivityManager.getActiveNetwork();
            if (network == null) {
                isConnected = false;
                return;
            }

            NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(network);
            if (capabilities == null) {
                isConnected = false;
                return;
            }

            isConnected = true;
            networkType = determineNetworkType(capabilities);
            networkName = determineNetworkName(context, capabilities);
            ipAddress = determineIpAddress();
            signalStrength = determineSignalStrength(context);
            carrierName = determineCarrierName(context);
            ssid = determineSSID(context);
            frequency = determineFrequency(context);
            linkSpeed = determineLinkSpeed(context);
            dnsServers = determineDnsServers();
        } else {
            NetworkInfo networkInfo = connectivityManager.getActiveNetworkInfo();
            if (networkInfo == null || !networkInfo.isConnected()) {
                isConnected = false;
                return;
            }

            isConnected = true;
            networkType = networkInfo.getTypeName();
            networkName = determineNetworkNameLegacy(context, networkInfo);
            ipAddress = determineIpAddress();
            signalStrength = determineSignalStrengthLegacy(context, networkInfo);
            carrierName = determineCarrierName(context);
            ssid = determineSSID(context);
            frequency = determineFrequency(context);
            linkSpeed = determineLinkSpeed(context);
            dnsServers = determineDnsServers();
        }
    }

    private String determineNetworkType(NetworkCapabilities capabilities) {
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return "WiFi";
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            return "Cellular";
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return "Ethernet";
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) {
            return "Bluetooth";
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
            return "VPN";
        } else {
            return "Unknown";
        }
    }

    private String determineNetworkName(Context context, NetworkCapabilities capabilities) {
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null) {
                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                if (wifiInfo != null) {
                    return wifiInfo.getSSID().replace("\"", "");
                }
            }
        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
            if (telephonyManager != null) {
                return telephonyManager.getNetworkOperatorName();
            }
        }
        return "Unknown";
    }

    private String determineIpAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;

                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr.getHostAddress().indexOf(':') == -1) { // IPv4
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "Unknown";
    }

    private String determineSignalStrength(Context context) {
        if (networkType.equals("WiFi")) {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null) {
                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                if (wifiInfo != null) {
                    return String.valueOf(wifiInfo.getRssi());
                }
            }
        } else if (networkType.equals("Cellular")) {
            TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
            if (telephonyManager != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    return String.valueOf(telephonyManager.getSignalStrength().getLevel());
                }
            }
        }
        return "Unknown";
    }

    private String determineCarrierName(Context context) {
        TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        if (telephonyManager != null) {
            return telephonyManager.getNetworkOperatorName();
        }
        return "Unknown";
    }

    private String determineSSID(Context context) {
        WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wifiManager != null) {
            WifiInfo wifiInfo = wifiManager.getConnectionInfo();
            if (wifiInfo != null) {
                return wifiInfo.getSSID().replace("\"", "");
            }
        }
        return "Unknown";
    }

    private int determineFrequency(Context context) {
        WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wifiManager != null) {
            WifiInfo wifiInfo = wifiManager.getConnectionInfo();
            if (wifiInfo != null) {
                return wifiInfo.getFrequency();
            }
        }
        return -1;
    }

    private int determineLinkSpeed(Context context) {
        WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wifiManager != null) {
            WifiInfo wifiInfo = wifiManager.getConnectionInfo();
            if (wifiInfo != null) {
                return wifiInfo.getLinkSpeed();
            }
        }
        return -1;
    }

    private String determineDnsServers() {
        try {
            Process process = Runtime.getRuntime().exec("getprop net.dns1");
            java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(process.getInputStream()));
            String dns1 = reader.readLine();
            process = Runtime.getRuntime().exec("getprop net.dns2");
            reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(process.getInputStream()));
            String dns2 = reader.readLine();
            return dns1 + ", " + dns2;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "Unknown";
    }

    private String determineNetworkNameLegacy(Context context, NetworkInfo networkInfo) {
        if (networkInfo.getType() == ConnectivityManager.TYPE_WIFI) {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null) {
                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                if (wifiInfo != null) {
                    return wifiInfo.getSSID().replace("\"", "");
                }
            }
        } else if (networkInfo.getType() == ConnectivityManager.TYPE_MOBILE) {
            TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
            if (telephonyManager != null) {
                return telephonyManager.getNetworkOperatorName();
            }
        }
        return "Unknown";
    }

    private String determineSignalStrengthLegacy(Context context, NetworkInfo networkInfo) {
        if (networkInfo.getType() == ConnectivityManager.TYPE_WIFI) {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null) {
                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                if (wifiInfo != null) {
                    return String.valueOf(wifiInfo.getRssi());
                }
            }
        } else if (networkInfo.getType() == ConnectivityManager.TYPE_MOBILE) {
            TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
            if (telephonyManager != null) {
                return String.valueOf(telephonyManager.getSignalStrength().getLevel());
            }
        }
        return "Unknown";
    }

    // Getters
    public String getNetworkType() {
        return networkType;
    }

    public String getNetworkName() {
        return networkName;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getSignalStrength() {
        return signalStrength;
    }

    public boolean isConnected() {
        return isConnected;
    }

    public String getCarrierName() {
        return carrierName;
    }

    public String getSSID() {
        return ssid;
    }

    public int getFrequency() {
        return frequency;
    }

    public int getLinkSpeed() {
        return linkSpeed;
    }

    public String getDnsServers() {
        return dnsServers;
    }
} 