package cn.paperfly.workbench;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Pure device representation and display rules for the PC desktop tray popovers. */
final class DesktopDeviceInventory {
    static final int BATTERY_UNKNOWN = -1;
    /** GATT Battery Service read is in flight; never render a fabricated number. */
    static final int BATTERY_PENDING = -2;

    static final class Device {
        final String name;
        final String address;
        final String kind;
        final boolean connected;
        final int battery;

        Device(String name, String address, String kind, boolean connected, int battery) {
            this.name = name == null || name.isEmpty() ? "未知设备" : name;
            this.address = address == null ? "" : address;
            this.kind = kind == null ? "蓝牙设备" : kind;
            this.connected = connected;
            this.battery = battery >= 0 && battery <= 100 ? battery
                    : battery == BATTERY_PENDING ? BATTERY_PENDING : BATTERY_UNKNOWN;
        }
    }

    private DesktopDeviceInventory() {}

    static String batteryLabel(int battery) {
        if (battery >= 0 && battery <= 100) return battery + "%";
        return battery == BATTERY_PENDING ? "读取中…" : "电量未知";
    }

    /** BLE Battery Level characteristic (0x2A19) is a single unsigned percentage byte. */
    static int batteryFromGatt(byte[] value) {
        if (value == null || value.length < 1) return BATTERY_UNKNOWN;
        int level = value[0] & 0xff;
        return level <= 100 ? level : BATTERY_UNKNOWN;
    }

    static boolean isStylus(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("mouse") || lower.contains("鼠标")) return false;
        return lower.contains("pencil") || lower.contains("stylus") || lower.contains("手写笔");
    }

    static boolean isInputDevice(String kind) {
        return kind != null && (kind.contains("键盘") || kind.contains("鼠标")
                || kind.contains("键鼠") || kind.contains("手写笔") || kind.contains("外设"));
    }

    static List<Device> sort(List<Device> source) {
        List<Device> out = new ArrayList<>(source);
        out.sort(Comparator.comparing((Device d) -> !d.connected).thenComparing(d -> d.name));
        return out;
    }

    /** First connected device with a system-reported battery, used by the compact tray badge. */
    static int connectedBattery(List<Device> devices) {
        for (Device d : devices) {
            if (d.connected && d.battery >= 0 && d.battery <= 100) return d.battery;
        }
        return BATTERY_UNKNOWN;
    }
}
