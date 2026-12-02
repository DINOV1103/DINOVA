#!/usr/bin/env bash
# DINOVA smoke test (v2): emulatorda APK'ni o'rnatib, asosiy oqimlarni bosib chiqadi, skrinshot oladi,
# haqiqiy AlarmManager eslatmasini (qurilma soatini oldinga surib) tekshiradi va crash'larni yig'adi.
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
swipe_up() { adb shell input swipe 540 1700 540 700 300; sleep 2; }
swipe_down() { adb shell input swipe 540 700 540 1900 300; sleep 2; }
# Element topilmasa pastga aylantirib qayta qidiradi
tap_scroll() { for i in 1 2 3; do tap "$1" && return 0; swipe_up; done; return 1; }
top() { swipe_down; swipe_down; swipe_down; }
ensure_app() { adb shell am start -n $PKG/.MainActivity >/dev/null 2>&1; sleep 2; }

adb root >/dev/null 2>&1; sleep 4; adb wait-for-device
adb shell settings put global auto_time 0 || true
adb logcat -c
adb install -r DINOVA.apk
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
adb shell am start -W -n $PKG/.MainActivity
shot 01_onboarding 6

tap "Ismingiz" && sleep 1 && adb shell input text "Muhiddin" && back
tap "Boshlash"
shot 02_home_hud 6

for t in "Hisobot%stayyorlash" "Sport%szal" "Kitob%soqish"; do
  tap_scroll "Tezkor vazifa" && sleep 1 && adb shell input text "$t" && back
  tap "Qoʻshish"; sleep 1
done
top

# Muharrir: eslatmali, yuqori muhimlikdagi vazifa (vaqt = keyingi to'liq soat)
REM_H=$(( ($(adb shell date +%H | tr -d '\r' | sed 's/^0//') + 1) % 24 ))
echo "reminder hour: $REM_H"
tap "Yangi vazifa"; sleep 2
tap "Vazifa nomi" && sleep 1 && adb shell input text "Uchrashuv%smijoz%sbilan" && back
tap "Yuqori"
tap "Eslatma"
shot 03_task_editor 1
tap "Saqlash"
shot 04_home_after_save 2

# Soat rejimlari
tap "Soat koʻrinishi"; shot 05_clock_flip 3
tap "Soat koʻrinishi"; shot 06_clock_minimal 3
tap "Soat koʻrinishi"; sleep 1

swipe_up; shot 07_home_bento 1
swipe_up; shot 08_home_timeline 1
swipe_up; shot 09_home_reminders 1
top

tap "Kalendar"; shot 11_calendar 3
tap "Valyuta"; shot 12_currency 10
swipe_up; swipe_up; shot 13_currency_chart 4
tap "Ob-havo"; shot 14_weather 10
tap "Boshqalar"; shot 15_more 2
tap "Budilnik"; sleep 2
tap "Yangi budilnik"; sleep 2
tap "Saqlash"; shot 16_alarms 2
back
tap "Pomodoro"; sleep 1; tap "Boshlash"; shot 17_pomodoro 3; back
swipe_up
tap "Statistika"; shot 18_stats 3; back
swipe_up; swipe_up
tap "Sozlamalar"; shot 19_settings 2
back

# ---- Haqiqiy eslatma: qurilma soatini eslatma vaqtidan 20 s keyinga surish ----
DEV_DATE=$(adb shell date +%Y-%m-%d | tr -d '\r')
SETSTR=$(python3 - "$DEV_DATE" "$REM_H" <<'EOF'
import sys, datetime
d = datetime.date.fromisoformat(sys.argv[1]); h = int(sys.argv[2])
if h == 0: d = d + datetime.timedelta(days=1)
t = datetime.datetime(d.year, d.month, d.day, h, 0, 20)
print(t.strftime("%m%d%H%M%Y.%S"))
EOF
)
echo "set device time -> $SETSTR"
adb shell date "$SETSTR"
sleep 12
adb shell cmd statusbar expand-notifications
shot 20_real_reminder 3
tap "Boshqa vaqt" && shot 21_reschedule 4
back
adb shell cmd statusbar collapse
ensure_app
# Vaqt chizig'ida bajarildi deb belgilash
tap "Bosh sahifa" || true
swipe_up; swipe_up
tap "Bajarildi deb belgilash"; shot 10_timeline_done 2

# Budilnik ekrani
adb shell am start -n $PKG/.notify.AlarmActivity --el alarm_id 1 >/dev/null
shot 22_alarm_screen 4
tap "Oʻchirish" || back

# Rus tili + kunduzgi mavzu
ensure_app
tap "Bosh sahifa" || true
top
tap "Sozlamalar"; sleep 2
tap "Til"; sleep 1
tap "Русский"; sleep 4
tap "Тема"; sleep 1
tap "Светлая"; sleep 2
back
tap "Главная"; top; shot 23_home_ru_light 3
swipe_up; shot 24_home_ru_light_bento 1

adb logcat -d > "$OUT/logcat.txt"
grep -E "FATAL EXCEPTION" -A 40 "$OUT/logcat.txt" > "$OUT/crashes.txt" || true
grep -iE "dinova" "$OUT/logcat.txt" | grep -E " [EW] " | tail -200 > "$OUT/app_log.txt" || true
adb shell dumpsys alarm | grep -A3 "uz.dinova" | head -60 > "$OUT/alarms.txt" || true
if [ -s "$OUT/crashes.txt" ]; then echo "=== CRASH ==="; head -80 "$OUT/crashes.txt"; else echo "No crashes"; fi
exit 0
