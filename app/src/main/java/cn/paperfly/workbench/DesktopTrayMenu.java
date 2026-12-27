package cn.paperfly.workbench;

/** Non-modal popovers anchored to PC desktop tray icons. */
final class DesktopTrayMenu {
    enum Kind {
        BLUETOOTH("蓝牙设备"),
        INPUT_DEVICES("键鼠与外设");

        final String label;
        Kind(String label) { this.label = label; }
    }

    private DesktopTrayMenu() {}
}
