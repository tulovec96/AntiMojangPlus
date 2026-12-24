package com.antimojangplus.core.policy;

import java.net.InetAddress;

/**
 * Classifies IPv4 and IPv6 addresses that must never be reached by a
 * server-supplied resource-pack URL (SEC-04).
 *
 * <p>Fail closed: malformed byte arrays are treated as blocked.</p>
 */
public final class IpAddressPolicy {
    private IpAddressPolicy() {}

    public static boolean isLocalOrReserved(InetAddress address) {
        return address == null || isLocalOrReserved(address.getAddress());
    }

    /** True for loopback, private, CGNAT, link-local, multicast, broadcast, reserved and mapped forms. */
    public static boolean isLocalOrReserved(byte[] raw) {
        if (raw == null) return true;
        if (raw.length == 4) return isReservedV4(raw);
        if (raw.length == 16) return isReservedV6(raw);
        return true;
    }

    private static boolean isReservedV4(byte[] b) {
        int a0 = b[0] & 0xFF;
        int a1 = b[1] & 0xFF;
        int a2 = b[2] & 0xFF;
        if (a0 == 0) return true;                              // 0.0.0.0/8 "this network"
        if (a0 == 10) return true;                             // 10.0.0.0/8 private
        if (a0 == 100 && a1 >= 64 && a1 <= 127) return true;   // 100.64.0.0/10 CGNAT
        if (a0 == 127) return true;                            // 127.0.0.0/8 loopback
        if (a0 == 169 && a1 == 254) return true;               // 169.254.0.0/16 link-local
        if (a0 == 172 && a1 >= 16 && a1 <= 31) return true;    // 172.16.0.0/12 private
        if (a0 == 192 && a1 == 0 && a2 == 0) return true;      // 192.0.0.0/24 IETF protocol assignments
        if (a0 == 192 && a1 == 0 && a2 == 2) return true;      // 192.0.2.0/24 TEST-NET-1
        if (a0 == 192 && a1 == 88 && a2 == 99) return true;    // 192.88.99.0/24 6to4 relay
        if (a0 == 192 && a1 == 168) return true;               // 192.168.0.0/16 private
        if (a0 == 198 && (a1 == 18 || a1 == 19)) return true;  // 198.18.0.0/15 benchmarking
        if (a0 == 198 && a1 == 51 && a2 == 100) return true;   // 198.51.100.0/24 TEST-NET-2
        if (a0 == 203 && a1 == 0 && a2 == 113) return true;    // 203.0.113.0/24 TEST-NET-3
        if (a0 >= 224) return true;                            // 224/4 multicast + 240/4 reserved + broadcast
        return false;
    }

    private static boolean isReservedV6(byte[] b) {
        // Unspecified :: and loopback ::1
        if (isAllZero(b, 0, 16)) return true;
        boolean first15Zero = isAllZero(b, 0, 15);
        if (first15Zero && b[15] == 1) return true;

        // IPv4-mapped ::ffff:a.b.c.d and IPv4-compatible ::a.b.c.d
        if (isAllZero(b, 0, 10) && (b[10] & 0xFF) == 0xFF && (b[11] & 0xFF) == 0xFF) {
            return isReservedV4(new byte[]{b[12], b[13], b[14], b[15]});
        }
        if (isAllZero(b, 0, 12)) {
            return isReservedV4(new byte[]{b[12], b[13], b[14], b[15]});
        }

        int b0 = b[0] & 0xFF;
        int b1 = b[1] & 0xFF;

        // 64:ff9b::/96 NAT64 and 64:ff9b:1::/48 local-use NAT64
        if (b0 == 0x00 && b1 == 0x64 && (b[2] & 0xFF) == 0xFF && (b[3] & 0xFF) == 0x9B) {
            if (isAllZero(b, 4, 12)) {
                return isReservedV4(new byte[]{b[12], b[13], b[14], b[15]});
            }
            return true;
        }
        // 100::/64 discard-only
        if (b0 == 0x01 && b1 == 0x00 && isAllZero(b, 2, 8)) return true;
        // 2001:db8::/32 documentation
        if (b0 == 0x20 && b1 == 0x01 && (b[2] & 0xFF) == 0x0D && (b[3] & 0xFF) == 0xB8) return true;
        // 2002::/16 6to4: check the embedded IPv4 address
        if (b0 == 0x20 && b1 == 0x02) {
            return isReservedV4(new byte[]{b[2], b[3], b[4], b[5]});
        }
        // fc00::/7 unique local
        if ((b0 & 0xFE) == 0xFC) return true;
        // fe80::/10 link-local
        if (b0 == 0xFE && (b1 & 0xC0) == 0x80) return true;
        // ff00::/8 multicast
        if (b0 == 0xFF) return true;
        return false;
    }

    private static boolean isAllZero(byte[] b, int from, int to) {
        for (int i = from; i < to; i++) {
            if (b[i] != 0) return false;
        }
        return true;
    }

    /** Parse a literal address (no DNS) and classify it; returns false for non-literals. */
    public static boolean isLocalLiteral(String host) {
        if (host == null) return false;
        String value = host.trim();
        if (value.startsWith("[") && value.endsWith("]")) {
            value = value.substring(1, value.length() - 1);
        }
        if (value.isEmpty()) return false;
        try {
            if (value.indexOf(':') >= 0) {
                byte[] raw = parseV6(value);
                return raw != null && isReservedV6(raw);
            }
            byte[] raw = parseV4(value);
            return raw != null && isReservedV4(raw);
        } catch (RuntimeException e) {
            return true; // fail closed on malformed literal-shaped input
        }
    }

    /** Strict dotted-quad parser; returns null when the text is not a literal IPv4 address. */
    public static byte[] parseV4(String value) {
        String[] parts = value.split("\\.", -1);
        if (parts.length != 4) return null;
        byte[] out = new byte[4];
        for (int i = 0; i < 4; i++) {
            String p = parts[i];
            if (p.isEmpty() || p.length() > 3) return null;
            for (int j = 0; j < p.length(); j++) {
                if (p.charAt(j) < '0' || p.charAt(j) > '9') return null;
            }
            int n;
            try {
                n = Integer.parseInt(p);
            } catch (NumberFormatException e) {
                return null;
            }
            if (n < 0 || n > 255) return null;
            out[i] = (byte) n;
        }
        return out;
    }

    /** Lenient IPv6 literal parser (supports :: compression and embedded IPv4); null if invalid. */
    public static byte[] parseV6(String raw) {
        if (raw == null || raw.isEmpty() || raw.indexOf(':') < 0) return null;
        String value = raw;
        int zone = value.indexOf('%');
        if (zone >= 0) value = value.substring(0, zone);
        if (value.equals("::")) return new byte[16];

        // Split on the first "::"
        int dc = value.indexOf("::");
        String left = dc >= 0 ? value.substring(0, dc) : value;
        String right = dc >= 0 ? value.substring(dc + 2) : "";
        if (dc >= 0 && right.contains("::")) return null;

        int[] leftGroups = parseGroups(left, true);
        int[] rightGroups = parseGroups(right, true);
        if (leftGroups == null || rightGroups == null) return null;

        int total = leftGroups.length + rightGroups.length;
        if (dc < 0) {
            if (total != 8) return null;
        } else if (total >= 8) {
            return null;
        }
        byte[] out = new byte[16];
        int pos = 0;
        for (int g : leftGroups) {
            out[pos++] = (byte) (g >> 8);
            out[pos++] = (byte) g;
        }
        int zeros = 8 - total;
        pos += zeros * 2;
        for (int g : rightGroups) {
            out[pos++] = (byte) (g >> 8);
            out[pos++] = (byte) g;
        }
        return out;
    }

    private static int[] parseGroups(String text, boolean allowEmpty) {
        if (text.isEmpty()) return allowEmpty ? new int[0] : null;
        String[] parts = text.split(":", -1);
        java.util.List<Integer> groups = new java.util.ArrayList<>();
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i];
            if (p.isEmpty()) return null;
            if (p.indexOf('.') >= 0) {
                if (i != parts.length - 1) return null;
                byte[] v4 = parseV4(p);
                if (v4 == null) return null;
                groups.add(((v4[0] & 0xFF) << 8) | (v4[1] & 0xFF));
                groups.add(((v4[2] & 0xFF) << 8) | (v4[3] & 0xFF));
                continue;
            }
            if (p.length() > 4) return null;
            int g;
            try {
                g = Integer.parseInt(p, 16);
            } catch (NumberFormatException e) {
                return null;
            }
            if (g < 0 || g > 0xFFFF) return null;
            groups.add(g);
        }
        int[] out = new int[groups.size()];
        for (int i = 0; i < out.length; i++) out[i] = groups.get(i);
        return out;
    }
}
