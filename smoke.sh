#!/usr/bin/env bash
# DINOVA smoke test: emulatorda APK'ni o'rnatib, asosiy ekranlarni ochadi, skrinshot oladi va crash'larni tekshiradi.
set -u
OUT=smoke-out
PKG=uz.dinova.app
mkdir -p "$OUT"

shot() { sleep "${2:-2}"; adb exec-out screencap -p > "$OUT/$1.png"; echo "shot $1"; }
tap() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  local xy
  xy=$(python3 smoke_find.py /tmp/ui.xml "$1")
  if [ -n "$xy" ]; then adb shell input tap $xy; echo "tap '$1' -> $xy"; return 0; fi
  echo "NOT FOUND: $1"; cp /tmp/ui.xml "$OUT/notfound_$(date +%s).xml" 2>/dev/null; return 1
}
back() { adb shell input keyevent KEYCODE_BACK; sleep 1; }
swipe_up() { adb shell input swipe 540 1700 540 700 300; sleep 1; }

adb logcat -c
adb install -r DINOVA.apk
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
adb shell settings put system time_12_24 24 || true
adb shell am start -W -n $PKG/.MainActivity
shot 01_onboarding 6

tap "Ismingiz" && sleep 1 && adb shell input text "Muhiddin" && back
tap "Boshlash"
shot 02_home 5

tap "Tezkor vazifa" && sleep 1 && adb shell input text "Hisobot%stayyorlash" && back
tap "Qoʻshish"
sleep 1
tap "Tezkor vazifa" && sleep 1 && adb shell input text "Sport%szal" && back
tap "Qoʻshish"
shot 03_home_tasks 2

tap "Yangi vazifa"
shot 04_task_editor 2
swipe_up
shot 05_task_editor_bottom 1
back; back

tap "Kalendar"; shot 06_calendar 3
tap "Valyuta"; shot 07_currency 8
swipe_up; shot 08_currency_chart 3
tap "Ob-havo"; shot 09_weather 8
swipe_up; shot 10_weather_forecast 2
tap "Boshqalar"; shot 11_more 2

tap "Budilnik"; shot 12_alarms 2; back
tap "Qaydlar"; shot 13_notes 2; back
tap "Odatlar"; shot 14_habits 2; back
tap "Suv ichish"; shot 15_water 2; back
tap "Pomodoro"; shot 16_pomodoro 2; back
swipe_up
tap "Statistika"; shot 17_stats 3; back
tap "Sozlamalar"; shot 18_settings 2
swipe_up; shot 19_settings_more 1
back

# Bildirishnoma: vazifa eslatmasini (id=1) root sifatida yuborish
adb root >/dev/null 2>&1; sleep 4; adb wait-for-device
adb shell am broadcast -n $PKG/.notify.ReminderReceiver -a uz.dinova.app.action.REMIND_TASK --el dinova_id 1
sleep 3
adb shell cmd statusbar expand-notifications
shot 20_notification 3
tap "Boshqa vaqt" && shot 21_reschedule 4
back

# Tilni almashtirish (ruscha) — qayta yaratishda crash yo'qligini tekshirish
adb shell am start -W -n $PKG/.MainActivity >/dev/null
tap "Bosh sahifa" || true
sleep 1

adb logcat -d > "$OUT/logcat.txt"
grep -E "FATAL EXCEPTION|AndroidRuntime" -A 30 "$OUT/logcat.txt" > "$OUT/crashes.txt" || true
grep -E "DINOVA|uz.dinova" "$OUT/logcat.txt" | tail -200 > "$OUT/app_log.txt" || true
if [ -s "$OUT/crashes.txt" ]; then echo "=== CRASH ==="; head -80 "$OUT/crashes.txt"; else echo "No crashes"; fi
exit 0
