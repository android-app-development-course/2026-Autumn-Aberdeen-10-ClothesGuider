#!/bin/bash
set -euo pipefail

project_dir="$(cd "$(dirname "$0")/.." && pwd)"
export ANDROID_HOME="$project_dir/.android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export ANDROID_AVD_HOME="$project_dir/.android-avd"
export ANDROID_USER_HOME="$project_dir/.android-user"

emulator="$ANDROID_HOME/emulator/emulator"
adb="$ANDROID_HOME/platform-tools/adb"
apk="$project_dir/dist/aggrebeauty-demo-debug.apk"
avd="Yizhuang_API35"
log="$ANDROID_USER_HOME/preview-emulator.log"

fail() { echo "$*" >&2; exit 1; }
[[ -x "$emulator" ]] || fail "未找到 Android 模拟器工具，请先安装或恢复 Android SDK 的 Emulator。"
[[ -x "$adb" ]] || fail "未找到 adb，请先安装或恢复 Android SDK 的 Platform Tools。"
[[ -f "$apk" ]] || fail "未找到安装包：$apk"
[[ -f "$ANDROID_AVD_HOME/$avd.ini" ]] || fail "未找到项目模拟器 $avd，请先恢复模拟器或通过 Android Studio 创建虚拟设备。"

if [[ "${1:-}" == "--check" ]]; then
    "$emulator" -list-avds | /usr/bin/grep -Fx "$avd" >/dev/null || fail "模拟器配置无法读取。"
    echo "检查通过：模拟器、adb、虚拟设备和安装包均可用。"
    exit 0
fi

find_device() {
    local serial status rest device_name
    while read -r serial status rest; do
        [[ "$serial" == emulator-* && "$status" == device ]] || continue
        device_name="$("$adb" -s "$serial" emu avd name 2>/dev/null | tr -d '\r' | sed -n '1p')"
        if [[ "$device_name" == "$avd" ]]; then
            printf '%s\n' "$serial"
            return 0
        fi
    done < <("$adb" devices)
    return 1
}

device="$(find_device || true)"
if [[ -z "$device" ]]; then
    mkdir -p "$ANDROID_USER_HOME"
    echo "正在打开模拟器，首次启动可能需要一两分钟…"
    nohup "$emulator" -avd "$avd" -gpu host -cores 2 -memory 2560 -no-audio -no-snapshot >"$log" 2>&1 </dev/null &
    emulator_pid=$!
fi

ready=false
for ((attempt = 0; attempt < 120; attempt++)); do
    if [[ -n "${emulator_pid:-}" ]] && ! kill -0 "$emulator_pid" 2>/dev/null; then
        fail "模拟器启动失败，日志位于：$log"
    fi
    device="$(find_device || true)"
    if [[ -n "$device" ]]; then
        booted="$("$adb" -s "$device" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
        if [[ "$booted" == 1 ]]; then ready=true; break; fi
    fi
    sleep 1
done
[[ "$ready" == true ]] || fail "模拟器尚未启动完成。等手机桌面出现后，再运行此脚本。日志：$log"

echo "正在安装衣妆有度演示版，已有应用数据会保留…"
"$adb" -s "$device" install -r "$apk"
"$adb" -s "$device" shell am start -n cn.yizhuang.app/.MainActivity
echo "应用已打开，可以直接在模拟器窗口操作。看完后关闭模拟器窗口即可。"
