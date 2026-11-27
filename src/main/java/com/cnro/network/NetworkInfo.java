
package com.cnro.network;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

public class NetworkInfo {

    public static class InterfaceInfo {
        private final String name;
        private final String displayName;
        private final String ipAddress;

        public InterfaceInfo(String name, String displayName, String ipAddress) {
            this.name = name;
            this.displayName = displayName;
            this.ipAddress = ipAddress;
        }

        public String getName() {
            return name;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getIpAddress() {
            return ipAddress;
        }
    }

    public List<InterfaceInfo> getActiveInterfaces() throws Exception {
        List<InterfaceInfo> results = new ArrayList<>();

        Enumeration<NetworkInterface> interfaces =
                NetworkInterface.getNetworkInterfaces();

        while (interfaces.hasMoreElements()) {
            NetworkInterface networkInterface = interfaces.nextElement();

            if (!networkInterface.isUp()
                    || networkInterface.isLoopback()
                    || networkInterface.isVirtual()) {
                continue;
            }

            Enumeration<InetAddress> addresses =
                    networkInterface.getInetAddresses();

            while (addresses.hasMoreElements()) {
                InetAddress address = addresses.nextElement();

                if (address instanceof Inet4Address
                        && !address.isLoopbackAddress()) {
                    results.add(new InterfaceInfo(
                            networkInterface.getName(),
                            networkInterface.getDisplayName(),
                            address.getHostAddress()
                    ));
                }
            }
        }

        return results;
    }
}
