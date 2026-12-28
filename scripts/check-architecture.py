#!/usr/bin/env python3
"""Keep configuration, persistence and layout independent of the live Android window host."""
from pathlib import Path
import re
import sys

root = Path(__file__).resolve().parents[1] / 'app/src/main/java/cn/paperfly/workbench'
errors = []
sources = {}
android_storage = {
    'android.content.Context', 'android.content.SharedPreferences', 'android.util.AtomicFile',
    'android.os.Handler', 'android.os.Looper',
}
pure_java = {
    'DiagnosticRedactor.java', 'FreeformGestureExclusion.java', 'LiveStageCleanup.java',
    'PlatformCapabilities.java', 'SecureWindowPolicy.java', 'ShellV2Result.java',
    'StylusInputPolicy.java', 'SyncScrollPolicy.java', 'PairSync.java', 'TouchScrollGesture.java', 'SplitEmphasis.java', 'SplitDrop.java',
    'DesktopSession.java', 'SpatialCanvasSession.java', 'SpatialDisplayPolicy.java', 'SliceGeometry.java', 'SliceSnap.java', 'TransferShelf.java',
    'StageLayout.java', 'StageCornerGesture.java', 'StagePresentation.java', 'StageMenuCustomization.java', 'StageSelection.java', 'WorkspaceModeSpec.java',
    'StageChromePolicy.java', 'StageSettingsSpec.java', 'WindowActionSpec.java', 'DividerActionSpec.java',
    'HyperRibbonSession.java', 'HyperQuickNavMath.java', 'ResizeVeilPolicy.java',
    'CardPlacement.java', 'ParallelSession.java', 'ParallelDividerPlan.java', 'OpenCanvasSession.java', 'OpenCanvasPair.java', 'OpenCanvasLayout.java', 'OpenCanvasPinchGesture.java', 'OpenCanvasPeekGesture.java',
    'OneStepLayout.java', 'OneStepVideo.java', 'OneStepReplacement.java', 'OneStepTrayState.java', 'OneStepSharePolicy.java',
    'TransferPolicy.java', 'TransferDelivery.java', 'ContentGrabPolicy.java',
    'StageReenterPolicy.java', 'StageRefreshRatePolicy.java', 'SceneDiagnosticsQueue.java', 'PreviewCopy.java', 'ScreenOffPolicy.java', 'PlayerBrightness.java', 'StandaloneWatchPolicy.java',
    'RailLazyLoadPolicy.java', 'CardSession.java', 'PaneLayout.java', 'WindowLoadQueue.java',
    'ScreenOnPolicy.java', 'HomeLayout.java', 'RailRadialMenuLayout.java',
    'WindowCanvasPolicy.java', 'ImeCanvasCompat.java', 'TaskHandoff.java',
    'TaskTerminationPolicy.java', 'DesktopClosePolicy.java', 'DesktopSnapTrigger.java', 'DesktopSnapPreferences.java', 'DesktopTaskbarAlignment.java', 'DesktopTaskbarLayout.java', 'DesktopTrayMenu.java', 'DesktopDeviceInventory.java', 'DesktopTaskManager.java', 'DesktopStatusPreferences.java', 'TaskRestore.java', 'EntryRoute.java', 'AdbEndpointIdentity.java',
    'AdbEndpointCatalog.java', 'AdbPrerequisites.java', 'RootActivationPolicy.java',
    'DockModel.java', 'MultitouchGesture.java', 'BridgeSource.java', 'ShizukuAccess.java',
    'InputFocusGate.java', 'LiveKeyCoordinator.java', 'LiveLaunchPolicy.java', 'AppLockPolicy.java',
    'CrossAppLaunchPolicy.java', 'ExternalTaskActivationPolicy.java', 'NotificationRoutes.java', 'AppCapabilitySignals.java', 'AppCapabilityProfiler.java',
    'ViewportPlanner.java', 'AppSearchIndex.java', 'AppPickerLayout.java', 'RotationHysteresisPolicy.java',
    'AppOrientationPolicy.java', 'LiveTouchQueue.java', 'LiveTouchTracker.java',
    'ActivityProbePolicy.java', 'PowerMonitorPolicy.java', 'StageReclaimPolicy.java',
    'QuickSettingsTilePolicy.java', 'WorkbenchUriPolicy.java', 'WorkbenchUriDispatch.java', 'DesktopGesture.java', 'GestureEntry.java', 'CornerEntryPolicy.java', 'DesktopTouchPanel.java', 'LiveCanvasPolicy.java', 'LiveMirrorPolicy.java',
    'ExternalDisplayPolicy.java', 'ExternalOutput.java', 'TrackpadEngine.java', 'TrackpadPointer.java', 'TrackpadScroll.java', 'ExternalInputCodec.java',
}
for path in sorted(root.rglob('*.java')):
    rel = path.relative_to(root)
    sources[rel] = path.read_text()
    imports = re.findall(r'^import\s+([\w.]+);', sources[rel], re.MULTILINE)
    for dependency in imports:
        if dependency.startswith('rikka.shizuku.') and rel.parts[0] != 'activation':
            errors.append(f'{rel}: Shizuku SDK is only allowed in activation/')
        if rel.parts[0] == 'model':
            allowed = dependency.startswith(('java.', 'cn.paperfly.workbench.model.'))
        elif rel.parts[0] == 'data':
            allowed = dependency.startswith(('java.', 'org.json.', 'cn.paperfly.workbench.model.',
                                              'cn.paperfly.workbench.data.')) or dependency in android_storage
        elif path.name in pure_java:
            allowed = dependency.startswith(('java.', 'cn.paperfly.workbench.model.'))
        else:
            continue
        if not allowed:
            errors.append(f'{rel}: invalid layer dependency {dependency}')

# Transient snap surfaces must never use the modal menu dialog: it dims the whole
# desktop and blocks the drag gesture, which made the layout picker feel stuck.
for name in ('DesktopSnapOverlay.java', 'DesktopSnapLayoutPicker.java', 'DesktopSnapAssist.java', 'DesktopTrayPopover.java'):
    text = sources.get(Path(name))
    if text is None:
        errors.append(f'{name}: transient snap surface is missing')
        continue
    code = re.sub(r'/\*.*?\*/', '', text, flags=re.DOTALL)
    code = re.sub(r'//.*', '', code)
    for forbidden in ('WorkbenchDialog', 'HostModalSurface', 'showWorkbenchDialog'):
        if forbidden in code:
            errors.append(f'{name}: transient snap UI must not use modal {forbidden}')

for name in ['MainActivity.java', 'StageActivity.java']:
    text = (root / name).read_text()
    if re.search(r'\.(?:get|put)String\("components"', text):
        errors.append(f'{name}: legacy component storage bypasses WorkspaceRepository')

main_text = (root / 'MainActivity.java').read_text()
on_start = re.search(r'protected void onStart\(\)\{.*?\n    \}', main_text, re.DOTALL)
if on_start is not None and 'StageActivity.closeForLaunch()' in on_start.group(0):
    errors.append('MainActivity.java: onStart must not close a retained Stage session')
stage_text = (root / 'StageActivity.java').read_text()
if re.search(r'onTrimMemory\(int level\)\{[^}]*TRIM_MEMORY_BACKGROUND', stage_text):
    errors.append('StageActivity.java: ordinary background trim must not end the retained session')
# Closing a window in PC desktop mode is a persisted policy choice: force-stop by
# default, or explicitly hand the task back to the physical display. Guard both
# branches so neither path can silently bypass the user's setting again.
close_method = re.search(r'private void remove\(AppWindow w\)\{.*?\n    \}', stage_text, re.DOTALL)
if close_method is None:
    errors.append('StageActivity.java: remove(AppWindow) is missing')
else:
    close_code = re.sub(r'/\*.*?\*/', '', close_method.group(0), flags=re.DOTALL)
    close_code = re.sub(r'//.*', '', close_code)
    if 'DesktopClosePolicy' not in close_code or 'detachWindow(w,false)' not in close_code:
        errors.append('StageActivity.java: remove(AppWindow) must dispatch through DesktopClosePolicy')
    if 'returnWindowToSystem' in close_code and 'DesktopClosePolicy.RETURN_TO_SYSTEM' not in close_code:
        errors.append('StageActivity.java: returnWindowToSystem must be gated by DesktopClosePolicy.RETURN_TO_SYSTEM')
controller_text = (root / 'DesktopModeController.java').read_text()
if 'DesktopSnapTrigger.reservesTopCenter' not in controller_text or 'setTopBar(y < 24 * dp)' in controller_text:
    errors.append('DesktopModeController.java: layout picker must be gated by the shared top-centre window geometry')
if 'DesktopSnapTrigger.reservesTopCenter' not in sources.get(Path('DesktopSession.java'), ''):
    errors.append('DesktopSession.java: top-edge preview must share the same top-centre geometry as the picker')
if '24 * dp' not in controller_text or '80 * dp' in controller_text:
    errors.append('DesktopModeController.java: top-centre trigger band must stay small (24dp)')
trigger_code = sources.get(Path('DesktopSnapTrigger.java'), '')
fraction = re.search(r'CENTER_HALF_FRACTION\s*=\s*([0-9.]+)f', trigger_code)
if fraction is None or not (0.14 <= float(fraction.group(1)) < 1.0 / 6.0):
    errors.append('DesktopSnapTrigger.java: top-centre half-width must widen sideways without reaching the 1/6 edge thirds')
overlay_code = sources.get(Path('DesktopSnapOverlay.java'), '')
if 'ACTION_DOWN' not in overlay_code or 'dismiss();' not in overlay_code:
    errors.append('DesktopSnapOverlay.java: outside tap must dismiss on ACTION_DOWN so the next gesture is not swallowed')
tray_popover = sources.get(Path('DesktopTrayPopover.java'), '')
if 'ACTION_DOWN' not in tray_popover or 'updateBattery' not in tray_popover:
    errors.append('DesktopTrayPopover.java: dismiss on ACTION_DOWN and support in-place battery updates')
pencil_code = sources.get(Path('DesktopPencilBattery.java'), '')
for token in ('0000180f-0000-1000-8000-00805f9b34fb', '00002a19-0000-1000-8000-00805f9b34fb',
              'gatt.close()', 'TIMEOUT_MS', 'HIT_CACHE_MS'):
    if token not in pencil_code:
        errors.append(f'DesktopPencilBattery.java: on-demand GATT reader must use standard BAS UUIDs, cache and release ({token})')
if 'DesktopPencilBattery.cached' not in sources.get(Path('DesktopTrayDevices.java'), ''):
    errors.append('DesktopTrayDevices.java: stylus battery must prefer the GATT cache before starting a read')
# An anonymous Host method that calls its own unqualified name recurses until
# StackOverflowError on onPause -> cancel(); require explicit outer qualification.
for rel, text in sources.items():
    for match in re.finditer(r'public\s+void\s+(\w+)\(\)\s*\{\s*\1\(\)\s*;\s*\}', text):
        errors.append(f'{rel}: unqualified self-recursion in {match.group(1)}()')
if 'StageActivity.this.dismissSnapOverlay()' not in stage_text:
    errors.append('StageActivity.java: Host.dismissSnapOverlay must delegate to StageActivity.this')
connect_method = re.search(r'private void connect\(\)\{.*?\n    \}', stage_text, re.DOTALL)
if connect_method is None or 'activateAutomatically()' not in connect_method.group(0):
    errors.append('StageActivity.java: connect() must auto-reactivate Shizuku before leaving on bridge death')
picker_text = sources.get(Path('DesktopSnapLayoutPicker.java'), '')
picker_code = re.sub(r'/\*.*?\*/', '', picker_text, flags=re.DOTALL)
picker_code = re.sub(r'//.*', '', picker_code)
if 'DesktopSnapTrigger.topBarOrigin' not in picker_code or '(overlay.getHeight() - h) / 2' in picker_code:
    errors.append('DesktopSnapLayoutPicker.java: Snap bar must be top-centred via DesktopSnapTrigger.topBarOrigin')

# Taskbar alignment is a persisted preference, and the Start entry must not be
# duplicated between the status widget and the centre icon dock.
taskbar_code = re.sub(r'/\*.*?\*/', '', sources.get(Path('DesktopTaskbar.java'), ''), flags=re.DOTALL)
taskbar_code = re.sub(r'//.*', '', taskbar_code)
if 'DesktopTaskbarLayout.centerLeft' not in taskbar_code or 'DesktopTaskbarLayout.fixedControls' not in taskbar_code:
    errors.append('DesktopTaskbar.java: icon alignment must use DesktopTaskbarLayout.centerLeft and shared size formulas')
if 'DesktopTaskbarAlignment.isLeft' not in (root / 'DesktopModeController.java').read_text():
    errors.append('DesktopModeController.java: taskbar alignment preference must be applied via DesktopTaskbarAlignment.isLeft')
if 'PC 模式' in taskbar_code or 'class StartButton' in taskbar_code:
    errors.append('DesktopTaskbar.java: remove the duplicate PC mode label and centre Start button')
if 'LiveTaskTermination.forceStopPackage' not in stage_text or 'desktopProcessSnapshot()' not in stage_text:
    errors.append('StageActivity.java: task manager must sample via the privileged binder and reuse the shared force-stop channel')
if 'WorkbenchService.run("/system/bin/top"' in stage_text or 'WorkbenchService.run("/system/bin/top"' in sources.get(Path('DesktopTaskManagerPanel.java'), ''):
    errors.append('PC desktop task manager must never run top in the host app process; use IWorkbenchService.desktopProcessSnapshot')
if 'DesktopStatusPreferences.compose' not in taskbar_code:
    errors.append('DesktopTaskbar.java: left status text must compose through DesktopStatusPreferences')
inventory_code = sources.get(Path('DesktopDeviceInventory.java'), '')
tray_menu_code = sources.get(Path('DesktopTrayMenu.java'), '')
if 'enum TrayIcon' not in inventory_code or 'trayIcon(boolean bluetoothEnabled' not in inventory_code or 'deviceKind(' not in inventory_code:
    errors.append('DesktopDeviceInventory.java: dynamic tray icon and device kind must be pure single source of truth')
if 'trayIconForKind(' not in inventory_code or 'final TrayIcon trayIcon' not in inventory_code or 'static int priority(' not in inventory_code:
    errors.append('DesktopDeviceInventory.java: tray icon precedence must be typed at construction, not parsed from display strings')
if 'DEVICES(' not in tray_menu_code or 'Kind.BLUETOOTH' in tray_menu_code or 'Kind.INPUT_DEVICES' in tray_menu_code:
    errors.append('DesktopTrayMenu.java: bluetooth and mouse tray buttons must be merged into one DEVICES menu')
if 'trayDevice' not in taskbar_code or 'iconForTray' not in taskbar_code or 'WorkbenchIcon.Kind.STYLUS' not in taskbar_code:
    errors.append('DesktopTaskbar.java: right tray must use a single dynamic device glyph with stylus and keyboard icons')
if 'desktopResolutionTag()' not in stage_text or 'scene.getWidth()' not in stage_text:
    errors.append('StageActivity.java: snap settings must show the live screen resolution from scene.getWidth()')

manifest = (root.parents[3] / 'AndroidManifest.xml').read_text()
main_activity = re.search(r'<activity\s+android:name="\.MainActivity"(.*?)</activity>', manifest, re.DOTALL)
if main_activity is None or 'android.intent.category.LAUNCHER' not in main_activity.group(1):
    errors.append('AndroidManifest.xml: MainActivity must be the direct desktop entry')
if 'android:name=".LauncherActivity"' in manifest:
    errors.append('AndroidManifest.xml: remove the noHistory launcher trampoline')
stage_activity = re.search(r'<activity\s+android:name="\.StageActivity"[^>]*', manifest)
if stage_activity is None or 'android:launchMode="singleTask"' not in stage_activity.group(0) or 'android:taskAffinity=".stage"' not in stage_activity.group(0):
    errors.append('AndroidManifest.xml: StageActivity must stay in its own singleTask affinity for warm recovery')

# BLUETOOTH_CONNECT permission boundary (Android 12+): every adapter/bonded-device/GATT
# entry point must check the runtime permission and degrade without fabricating state.
if 'android.permission.BLUETOOTH_CONNECT' not in manifest:
    errors.append('AndroidManifest.xml: BLUETOOTH_CONNECT must be declared for PC tray device discovery')
tray_devices_code = sources.get(Path('DesktopTrayDevices.java'), '')
pencil_code = sources.get(Path('DesktopPencilBattery.java'), '')
if 'checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)' not in tray_devices_code or 'permissionMissing' not in tray_devices_code:
    errors.append('DesktopTrayDevices.java: query() must gate on BLUETOOTH_CONNECT and expose permissionMissing')
if not re.search(r'isConnected\s*\?\s*batteryLevel\(', tray_devices_code):
    errors.append('DesktopTrayDevices.java: battery and on-demand GATT must only run for connected devices')
if 'BATTERY_LEVEL_METHOD' not in tray_devices_code or 'class.getMethod("getBatteryLevel")' not in tray_devices_code:
    errors.append('DesktopTrayDevices.java: hidden getBatteryLevel reflection must be cached once per process')
if 'checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)' not in pencil_code or 'MISS_CACHE_MS' not in pencil_code:
    errors.append('DesktopPencilBattery.java: GATT read must gate on BLUETOOTH_CONNECT and back off failed reads')
perm_method = re.search(r'onRequestPermissionsResult\(int requestCode,String\[\] permissions,int\[\] grantResults\)\{.*?\n    \}', stage_text, re.DOTALL)
if perm_method is None or 'REQUEST_DESKTOP_BLUETOOTH' not in perm_method.group(0) or 'if(!granted)' not in perm_method.group(0):
    errors.append('StageActivity.java: BLUETOOTH_CONNECT denial must be handled explicitly')
elif 'refreshDesktopTrayDevices()' not in perm_method.group(0).split('if(!granted)')[-1]:
    errors.append('StageActivity.java: BLUETOOTH_CONNECT result must refresh tray state after denial')
tray_menu_method = re.search(r'private void showDesktopTrayMenu\(.*?\n    \}', stage_text, re.DOTALL)
if (tray_menu_method is None or 'refreshDesktopTrayDevices()' not in tray_menu_method.group(0)
        or 'snapshot.devices' in tray_menu_method.group(0).split('pendingGatt')[-1]):
    errors.append('StageActivity.java: GATT callback must re-read live state instead of writing back a stale snapshot')

# Shizuku privileged Binder whitelist: fixed transaction ids, caller uid check,
# strict package-name validation and no arbitrary command execution.
aidl = (root.parents[3] / 'aidl/cn/paperfly/workbench/IWorkbenchService.aidl').read_text()
service_code = sources.get(Path('WorkbenchService.java'), '')
if not re.search(r'Bundle desktopProcessSnapshot\(\)\s*=\s*60\s*;', aidl):
    errors.append('IWorkbenchService.aidl: desktopProcessSnapshot must keep transaction id 60')
if not re.search(r'boolean desktopForceStop\(String packageName, int userId\)\s*=\s*61\s*;', aidl):
    errors.append('IWorkbenchService.aidl: desktopForceStop must keep transaction id 61')
if re.search(r'\b(?:exec|shell|runCommand|eval)\s*\(', aidl):
    errors.append('IWorkbenchService.aidl: no arbitrary command execution may be exposed over Binder')
for token in ('checkCaller()', 'PACKAGE_NAME.matcher(packageName)', 'WORKBENCH_PACKAGE.equals(packageName)', 'userId < 0'):
    if token not in service_code:
        errors.append(f'WorkbenchService.java: privileged whitelist guard missing {token}')

# Performance hot path: draw/touch surfaces and the tray must never do synchronous
# IPC, disk reads or Bluetooth/GATT calls; privileged process sampling is throttled.
hot_paths = ('DesktopTaskbar.java', 'DesktopSnapOverlay.java', 'DesktopSnapLayoutPicker.java',
             'DesktopSnapAssist.java', 'DesktopTrayPopover.java')
hot_forbidden = ('DesktopTrayDevices.query(', 'desktopProcessSnapshot(', 'connectGatt(',
                 'getBondedDevices(', 'runWithTimeout(', 'TrafficStats.getTotal')
for name in hot_paths:
    code = re.sub(r'/\*.*?\*/', '', sources.get(Path(name), ''), flags=re.DOTALL)
    code = re.sub(r'//.*', '', code)
    for token in hot_forbidden:
        if token in code:
            errors.append(f'{name}: draw/touch hot path must not perform {token}')
panel_code = sources.get(Path('DesktopTaskManagerPanel.java'), '')
intervals = [int(m) for m in re.findall(r'postDelayed\(this::refresh,\s*(\d+)\)', panel_code)]
if not intervals or min(intervals) < 2000:
    errors.append('DesktopTaskManagerPanel.java: privileged process sampling must not poll faster than 2000ms')

# Snap picker visibility must have a single source of truth: the actual overlay.
# A mirrored boolean in Frame could be left set when showSnapLayoutPicker bails out,
# swallowing ACTION_UP and leaving pressed != null until the process is restarted.
# Conversely, the top Snap bar is a non-modal preview that follows the drag; only
# the maximize-button flyout (snapLayoutPicker returning true) may take over the gesture.
controller_code = sources.get(Path('DesktopModeController.java'), '')
if re.search(r'\bpickerShown\b', controller_code):
    errors.append('DesktopModeController.java: snap picker visibility must query host.snapPickerShowing(), not a mirrored boolean')
if 'snapPickerShowing()' not in controller_code:
    errors.append('DesktopModeController.java: host.snapPickerShowing() contract missing')
if re.search(r'if\s*\(\s*host\.snapPickerShowing\(\)\s*\)\s*return\s+true\s*;', controller_code):
    errors.append('DesktopModeController.java: top Snap bar must not consume drag events; gate on flyoutGesture')
if 'if (flyoutGesture) {' not in controller_code:
    errors.append('DesktopModeController.java: only the maximize-button flyout may consume the gesture')
if 'if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)' not in controller_code \
        or 'pressed = null;' not in controller_code:
    errors.append('DesktopModeController.java: flyout gesture must release pressed on ACTION_UP/CANCEL')

from public_hygiene import check_repo as check_public_hygiene
errors.extend(check_public_hygiene(Path(__file__).resolve().parents[1]))

# Report generation must never change the result of the boundary checks.
try:
    from architecture_health import write_report
    report = write_report(Path(__file__).resolve().parents[1], sources, errors)
    print(f'架构健康图已刷新  {report}')
except Exception as exc:
    print(f'架构健康图未刷新，旧图可能已过期  {exc}', file=sys.stderr)

if errors:
    print('\n'.join(errors), file=sys.stderr)
    sys.exit(1)
print('Architecture boundaries passed: model, storage, layout and legacy persistence access.')
