package cn.paperfly.workbench;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public final class DesktopDeviceInventoryTest {
    @Test public void batteryLabelNeverInventsPercentages() {
        assertEquals("0%", DesktopDeviceInventory.batteryLabel(0));
        assertEquals("100%", DesktopDeviceInventory.batteryLabel(100));
        assertEquals("电量未知", DesktopDeviceInventory.batteryLabel(-1));
        assertEquals("电量未知", DesktopDeviceInventory.batteryLabel(101));
        assertEquals("电量未知", DesktopDeviceInventory.batteryLabel(-100));
        assertEquals("读取中…", DesktopDeviceInventory.batteryLabel(DesktopDeviceInventory.BATTERY_PENDING));
    }

    @Test public void gattBatteryLevelParsesUnsignedByteAndRejectsInvalid() {
        assertEquals(71, DesktopDeviceInventory.batteryFromGatt(new byte[]{0x47}));
        assertEquals(0, DesktopDeviceInventory.batteryFromGatt(new byte[]{0}));
        assertEquals(100, DesktopDeviceInventory.batteryFromGatt(new byte[]{(byte) 100}));
        assertEquals(DesktopDeviceInventory.BATTERY_UNKNOWN,
                DesktopDeviceInventory.batteryFromGatt(new byte[]{(byte) 101}));
        assertEquals(DesktopDeviceInventory.BATTERY_UNKNOWN,
                DesktopDeviceInventory.batteryFromGatt(new byte[0]));
        assertEquals(DesktopDeviceInventory.BATTERY_UNKNOWN,
                DesktopDeviceInventory.batteryFromGatt(null));
        assertTrue(DesktopDeviceInventory.isStylus("HONOR Magic-Pencil 3"));
        assertTrue(DesktopDeviceInventory.isStylus("Magic-Pencil 2"));
        assertFalse(DesktopDeviceInventory.isStylus("Magic-Pencil 2 Mouse"));
    }

    @Test public void pendingReadIsNeverReportedAsConnectedBattery() {
        DesktopDeviceInventory.Device pending = new DesktopDeviceInventory.Device(
                "HONOR Magic-Pencil 3", "C0:28:0B:20:D0:B0", "手写笔", true,
                DesktopDeviceInventory.BATTERY_PENDING);
        assertEquals(DesktopDeviceInventory.BATTERY_PENDING, pending.battery);
        assertEquals("读取中…", DesktopDeviceInventory.batteryLabel(pending.battery));
        assertEquals(DesktopDeviceInventory.BATTERY_UNKNOWN,
                DesktopDeviceInventory.connectedBattery(Arrays.asList(pending)));
    }

    @Test public void inputDevicesRecogniseKeyboardMouseAndStylus() {
        assertTrue(DesktopDeviceInventory.isInputDevice("键盘"));
        assertTrue(DesktopDeviceInventory.isInputDevice("鼠标"));
        assertTrue(DesktopDeviceInventory.isInputDevice("键鼠 / 外设"));
        assertTrue(DesktopDeviceInventory.isInputDevice("手写笔"));
        assertFalse(DesktopDeviceInventory.isInputDevice("音频设备"));
        assertFalse(DesktopDeviceInventory.isInputDevice("手机"));
    }

    @Test public void connectedDevicesSortFirstAndExposeBattery() {
        DesktopDeviceInventory.Device off = new DesktopDeviceInventory.Device(
                "蓝牙耳机", "AA:01", "音频设备", false, 80);
        DesktopDeviceInventory.Device mouse = new DesktopDeviceInventory.Device(
                "Mouse", "AA:02", "鼠标", true, 67);
        DesktopDeviceInventory.Device pen = new DesktopDeviceInventory.Device(
                "Magic-Pencil 3", "AA:03", "手写笔", true, -1);
        List<DesktopDeviceInventory.Device> sorted =
                DesktopDeviceInventory.sort(Arrays.asList(off, mouse, pen));
        assertEquals("Magic-Pencil 3", sorted.get(0).name);
        assertEquals("Mouse", sorted.get(1).name);
        assertEquals("蓝牙耳机", sorted.get(2).name);
        assertEquals(67, DesktopDeviceInventory.connectedBattery(sorted));
        assertEquals("未知设备", new DesktopDeviceInventory.Device(null, "", null, false, -1).name);
        assertEquals(DesktopDeviceInventory.BATTERY_UNKNOWN, sorted.get(0).battery);
    }
}
