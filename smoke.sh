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
  echo "NOT FOUND: $1"; cp /tmp/ui.xml "$OUT/notfound_$(date +%s%N).xml" 2>/dev/null; return 1
}
back() { adb shell input keyevent KEYCODE_BACK; sleep 1; }
swipe_up() { adb shell input swipe 540 1700 540 700 300; sleep 1; }
swipe_down() { adb shell input swipe 540 700 540 1900 300; sleep 1; }
ensure_app() { adb shell am start -n $PKG/.MainActivity >/dev/null 2>&1; sleep 2; }

adb root >/dev/null 2>&1; sleep 4; adb wait-for-device
adb logcat -c
adb install -r DINOVA.apk
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
adb shell am start -W -n $PKG/.MainActivity
shot 01_onboarding 6

tap "Ismingiz" && sleep 1 && adb shell input text "Muhiddin" && back
tap "Boshlash"
shot 02_home 6

for t in "Hisobot%stayyorlash" "Sport%szal" "Kitob%soqish"; do
  tap "Tezkor vazifa" && sleep 1 && adb shell input text "$t" && back
  tap "Qoʻshish"; sleep 1
done
shot 03_home_tasks 2

# Muharrir: yangi vazifa + eslatma
tap "Yangi vazifa"; sleep 2
tap "Vazifa nomi" && sleep 1 && adb shell input text "Uchrashuv%smijoz%sbilan" && back
tap "Yuqori"
shot 04_task_editor 1
tap "Saqlash"
shot 05_home_after_save 2
# Bitta vazifani bajarildi deb belgilash
tap "Bajarildi deb belgilash"
shot 06_home_done 2
swipe_up; shot 07_home_bottom 1

tap "Kalendar"; shot 08_calendar 3
tap "Valyuta"; shot 09_currency 10
swipe_up; swipe_up; shot 10_currency_chart 4
tap "Ob-havo"; shot 11_weather 10
swipe_up; shot 12_weather_forecast 2
tap "Boshqalar"; shot 13_more 2

tap "Budilnik"; sleep 2
tap "Yangi budilnik"; sleep 2
shot 14_alarm_editor 1
tap "Saqlash"
shot 15_alarms 2
back
tap "Qaydlar"; sleep 2
tap "Yangi qayd"; sleep 2
tap "Sarlavha" && sleep 1 && adb shell input text "Goyalar" && back
tap "Matn" && sleep 1 && adb shell input text "DINOVA%suchun%syangi%sfunksiyalar" && back
tap "Saqlash"; sleep 1
shot 16_notes 2
back
tap "Odatlar"; shot 17_habits 2; back
tap "Suv ichish"; sleep 2; tap "+250 ml"; tap "+500 ml"; shot 18_water 2; back
tap "Pomodoro"; sleep 1; tap "Boshlash"; shot 19_pomodoro 3; back
tap "Tugʻilgan kunlar"; shot 20_birthdays 2; back
swipe_up
tap "Statistika"; shot 21_stats 3; swipe_up; shot 22_stats_more 1; back
swipe_up; swipe_up
tap "Sozlamalar"; shot 23_settings 2
swipe_up; shot 24_settings_more 1
back

# Bildirishnoma: vazifa eslatmasi (id=1)
adb shell am broadcast -n $PKG/.notify.ReminderReceiver -a uz.dinova.app.action.REMIND_TASK --el dinova_id 1
sleep 3
adb shell cmd statusbar expand-notifications
shot 25_notification 3
tap "Boshqa vaqt" && shot 26_reschedule 4
back
adb shell cmd statusbar collapse

# Budilnik ekrani (to'liq ekran)
adb shell am start -n $PKG/.notify.AlarmActivity --el alarm_id 1 >/dev/null
shot 27_alarm_screen 3
tap "Oʻchirish" || back

# Bildirishnomalar markazi
ensure_app
tap "Bosh sahifa" || true
swipe_down; swipe_down
tap "Bildirishnomalar"; shot 28_notifications 2; back

# Til: ruscha (Activity qayta yaratiladi)
swipe_down
tap "Sozlamalar"; sleep 1
tap "Til"; sleep 1
tap "Русский"; shot 29_russian_settings 4
back
tap "Главная"; shot 30_home_ru 3

# Kunduzgi mavzu
swipe_down; swipe_down
tap "Настройки"; sleep 1
tap "Тема"; sleep 1
tap "Светлая"; sleep 2
back
tap "Главная"; shot 31_home_light 3

adb logcat -d > "$OUT/logcat.txt"
grep -E "FATAL EXCEPTION" -A 40 "$OUT/logcat.txt" > "$OUT/crashes.txt" || true
grep -E "E/.*(dinova|DINOVA)|DINOVA" "$OUT/logcat.txt" | tail -200 > "$OUT/app_log.txt" || true
if [ -s "$OUT/crashes.txt" ]; then echo "=== CRASH ==="; head -80 "$OUT/crashes.txt"; else echo "No crashes"; fi
exit 0
