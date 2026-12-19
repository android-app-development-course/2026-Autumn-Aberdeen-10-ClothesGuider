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
built_apk="$project_dir/app/build/outputs/apk/debug/app-debug.apk"
if [[ -f "$built_apk" && ( ! -f "$apk" || "$built_apk" -nt "$apk" ) ]]; then
    apk="$built_apk"
fi
avd="Yizhuang_API35"
log="$ANDROID_USER_HOME/preview-emulator.log"

fail() { echo "$*" >&2; exit 1; }
[[ -x "$emulator" ]] || fail "未找到 Android 模拟器工具，请先安装或恢复 Android SDK 的 Emulator。"
[[ -x "$adb" ]] || fail "未找到 adb，请先安装或恢复 Android SDK 的 Platform Tools。"
[[ -f "$apk" ]] || fail "未找到安装包。请先在项目根目录运行 ./gradlew assembleDebug。"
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

# Both clients use the same local account service. Guest access also works offline.
auth_health() {
    curl --noproxy '*' -fsS --max-time 2 http://127.0.0.1:8877/health 2>/dev/null |
        python3 -c 'import json, sys; sys.exit(json.load(sys.stdin).get("service") != "aggrebeauty")' 2>/dev/null
}
if ! auth_health; then
    mkdir -p "$ANDROID_USER_HOME"
    PORT=8877 nohup python3 "$project_dir/backend/server.py" >"$ANDROID_USER_HOME/preview-api.log" 2>&1 </dev/null &
    api_pid=$!
    for ((attempt = 0; attempt < 10; attempt++)); do
        auth_health && break
        kill -0 "$api_pid" 2>/dev/null || break
        sleep 0.5
    done
fi
if auth_health; then
    "$adb" -s "$device" reverse tcp:8877 tcp:8877 || echo "账号服务连接失败，可以选择「先逛逛」。" >&2
else
    echo "账号服务未就绪，可以选择「先逛逛」。请检查 8877 端口或 preview-api.log。" >&2
fi

echo "正在安装衣妆有度演示版，已有应用数据会保留…"
"$adb" -s "$device" install -r "$apk"
"$adb" -s "$device" shell input keyevent KEYCODE_WAKEUP
"$adb" -s "$device" shell wm dismiss-keyguard
"$adb" -s "$device" shell am start -n cn.yizhuang.app/.MainActivity
echo "应用已打开，可以直接在模拟器窗口操作。看完后关闭模拟器窗口即可。"
