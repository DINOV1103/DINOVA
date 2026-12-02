#!/usr/bin/env bash
# DINOVA 3.0 emulator tekshiruvi. Ketma-ketlik:
#   0) emulator (instrumented) testlari — gradle connectedDebugAndroidTest
#   1) 1.0 → 3.0 va 2.0 → 3.0 haqiqiy APK yangilanishi: imzo mosligi, DB migratsiyasi, ma'lumot saqlanishi
#   2) Kalit almashtirish himoyasi: faqat eski kalit bilan imzolangan APK yangilangan ilova ustiga o'rnatilmasligi
#   3) Toza o'rnatish: barcha ekranlar skrinshoti, haqiqiy eslatma (soatni surib), bildirishnoma tugmalari,
#      saqlanadigan kechiktirish, qayta yuklashdan keyin signallarni tiklash, rus tili + kunduzgi mavzu
#   4) Unumdorlik o'lchovlari (sovuq start, kadrlar, xotira) va crash'lar
set -u
OUT=smoke-out
PKG=uz.dinova.app
DB=/data/data/$PKG/databases/dinova.db
mkdir -p "$OUT"
SUM="$OUT/summary.txt"
: > "$SUM"

log() { echo "$*" | tee -a "$SUM"; }
shot() { sleep "${2:-2}"; adb exec-out screencap -p > "$OUT/$1.png"; echo "shot $1"; }
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1; }
tap() {
  dump
  local xy
  xy=$(python3 smoke_find.py /tmp/ui.xml "$1")
  if [ -n "$xy" ]; then adb shell input tap $xy; echo "tap '$1' -> $xy"; return 0; fi
  echo "NOT FOUND: $1"; cp /tmp/ui.xml "$OUT/notfound_$(date +%s%N).xml" 2>/dev/null; return 1
}
has() { dump; [ -n "$(python3 smoke_find.py /tmp/ui.xml "$1")" ]; }
back() { adb shell input keyevent KEYCODE_BACK; sleep 1; }
swipe_up() { adb shell input swipe 540 1750 540 750 350; sleep 2; }
swipe_down() { adb shell input swipe 540 700 540 1900 300; sleep 2; }
tap_scroll() { for i in 1 2 3 4; do tap "$1" && return 0; swipe_up; done; return 1; }
top() { swipe_down; swipe_down; swipe_down; }
start_app() { adb shell am start -W -n $PKG/.MainActivity >/dev/null 2>&1; sleep "${1:-4}"; }
sql() { adb shell "sqlite3 $DB \"$1\"" 2>/dev/null | tr -d '\r'; }
type_text() { adb shell input text "$1"; sleep 1; }
quick_add() { tap_scroll "Tezkor vazifa" && sleep 1 && type_text "$1" && back && tap "Qoʻshish"; sleep 1; }
wait_boot() {
  adb wait-for-device
  for i in $(seq 1 90); do
    [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && return 0
    sleep 2
  done
  return 1
}

adb root >/dev/null 2>&1; sleep 4; adb wait-for-device
adb shell settings put global auto_time 0 || true
HAVE_SQL=0; adb shell "which sqlite3" >/dev/null 2>&1 && HAVE_SQL=1
log "sqlite3 on device: $HAVE_SQL"

# ---------------------------------------------------------------- 0) Instrumented testlar
# Ikki bosqich: (A) ma'lumot/eslatma/migratsiya testlari, (B) Compose UI navigatsiya testi.
# Har bosqichning o'z vaqt chegarasi bor — bittasi osilib qolsa, ikkinchisining natijasi yo'qolmaydi.
run_connected() {  # $1 = nom, $2 = vaqt (s), $3 = runner argumenti
  log "== 0$1) connectedDebugAndroidTest $3"
  rm -rf build-project/app/build/outputs/androidTest-results/connected
  ( cd build-project && timeout "$2" gradle connectedDebugAndroidTest --no-daemon --stacktrace "$3" ) > "$OUT/connected_$1.log" 2>&1
  local code=$?
  log "connected tests ($1) exit code: $code$([ $code = 124 ] && echo ' (TIMEOUT)')"
  mkdir -p "$OUT/androidTest_$1"
  cp -r build-project/app/build/outputs/androidTest-results/connected/. "$OUT/androidTest_$1/" 2>/dev/null || true
  grep -E "Tests [0-9]+/[0-9]+ completed|tests completed|FAILED|Finished" "$OUT/connected_$1.log" | tail -5 | tee -a "$SUM"
}
run_connected A 900 "-Pandroid.testInstrumentationRunnerArguments.notClass=uz.dinova.app.NavigationTest"
run_connected B 420 "-Pandroid.testInstrumentationRunnerArguments.class=uz.dinova.app.NavigationTest"
adb uninstall $PKG.debug >/dev/null 2>&1 || true
adb uninstall $PKG.debug.test >/dev/null 2>&1 || true

# ---------------------------------------------------------------- 1) Yangilash testlari
upgrade_test() {  # $1 = eski apk, $2 = yorliq
  local old="$1" tag="$2"
  log "== 1) Upgrade $tag -> 3.0"
  adb uninstall $PKG >/dev/null 2>&1 || true
  adb install "$old" | tee -a "$SUM"
  adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
  start_app 6
  tap "Boshlash"; sleep 4
  quick_add "${tag}%stopshiriq%sA"
  quick_add "${tag}%stopshiriq%sB"
  if [ "$tag" = "v2.0" ]; then
    top
    # 2.0 da soat ko'rinishini "Flip" ga o'tkazamiz — 3.0 bu eski sozlamani e'tiborsiz qoldirishi kerak
    tap "Soat koʻrinishi"; sleep 2
  fi
  top; shot "U_${tag}_before" 2
  adb shell am force-stop $PKG; sleep 2
  if [ "$HAVE_SQL" = 1 ]; then
    sql "INSERT INTO notes (title, content, color, pinned, createdAt, updatedAt) VALUES ('Eski qayd', '$tag dan', 1, 1, 1, 1);"
    sql "INSERT INTO habits (name, icon, color, createdAt) VALUES ('Kitob', '📚', 2, 1);"
    log "before: user_version=$(sql 'PRAGMA user_version;') tasks=$(sql 'SELECT COUNT(*) FROM tasks;') notes=$(sql 'SELECT COUNT(*) FROM notes;') habits=$(sql 'SELECT COUNT(*) FROM habits;')"
    sql "SELECT id, title, completed FROM tasks ORDER BY id;" > "$OUT/U_${tag}_tasks_before.txt"
  fi
  log "install -r 3.0 over $tag:"
  adb install -r DINOVA.apk 2>&1 | tee -a "$SUM"
  start_app 8
  shot "U_${tag}_after_3.0" 2
  adb shell am force-stop $PKG; sleep 2
  if [ "$HAVE_SQL" = 1 ]; then
    log "after: user_version=$(sql 'PRAGMA user_version;') tasks=$(sql 'SELECT COUNT(*) FROM tasks;') notes=$(sql 'SELECT COUNT(*) FROM notes;') habits=$(sql 'SELECT COUNT(*) FROM habits;')"
    log "after: tasks columns: $(sql 'PRAGMA table_info(tasks);' | cut -d'|' -f2 | tr '\n' ' ')"
    log "after: tasks indexes: $(sql 'PRAGMA index_list(tasks);' | cut -d'|' -f2 | tr '\n' ' ')"
    sql "SELECT id, title, completed FROM tasks ORDER BY id;" > "$OUT/U_${tag}_tasks_after.txt"
    if diff -q "$OUT/U_${tag}_tasks_before.txt" "$OUT/U_${tag}_tasks_after.txt" >/dev/null; then log "RESULT $tag: tasks identical after upgrade"; else log "RESULT $tag: TASKS DIFFER"; fi
  fi
  adb shell pm dump $PKG | grep -E "versionName|versionCode" | head -2 | tee -a "$SUM"
}
upgrade_test DINOVA-1.0.apk v1.0
upgrade_test DINOVA-2.0.apk v2.0

# ---------------------------------------------------------------- 2) Rollback himoyasi
log "== 2) Old-key-only APK over rotated 3.0 (must be rejected)"
adb install -r DINOVA-oldkey.apk 2>&1 | tee -a "$SUM"
adb shell dumpsys package $PKG | grep -iE "signatures|pastSigs|signing" | head -5 | tee -a "$SUM"

# ---------------------------------------------------------------- 3) Toza o'rnatish
log "== 3) Fresh install UI flow"
adb uninstall $PKG >/dev/null 2>&1 || true
adb logcat -c
adb install DINOVA.apk | tee -a "$SUM"
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
start_app 6
shot 01_onboarding 2
tap "Ismingiz" && sleep 1 && type_text "DINOV" && back
tap "Boshlash"
shot 02_home_empty 6

for t in "Hisobot%stayyorlash" "Sport%szal" "Kitob%soqish"; do quick_add "$t"; done
top

REM_H=$(( ($(adb shell date +%H | tr -d '\r' | sed 's/^0//') + 1) % 24 ))
log "reminder hour: $REM_H"
tap "Yangi vazifa"; sleep 2
tap "Vazifa nomi" && sleep 1 && type_text "Uchrashuv%smijoz%sbilan" && back
tap "Yuqori"
tap "Eslatma"
shot 05_task_editor 1
tap "Saqlash"; sleep 2
# Ertangi eslatmali vazifa (qayta yuklash testi uchun)
tap "Yangi vazifa"; sleep 2
tap "Vazifa nomi" && sleep 1 && type_text "Ertangi%shisobot" && back
tap "Ertaga"; tap "Eslatma"; tap "Saqlash"; sleep 2
top
shot 03_home_top 2
swipe_up; shot 04_home_widgets 1
swipe_up; shot 06_home_timeline 1
swipe_up; shot 07_home_timeline_more 1
top

tap "Kalendar"; shot 10_calendar 3
tap "Valyuta"; shot 11_currency 10
swipe_up; shot 12_currency_converter 2
swipe_up; shot 13_currency_chart 4
tap "Ob-havo"; shot 14_weather 10
swipe_up; shot 15_weather_details 2
tap "Boshqalar"; shot 16_more 2
tap "Budilnik"; sleep 2; tap "Yangi budilnik"; sleep 2; tap "Saqlash"; shot 17_alarms 2; back
tap "Qaydlar"; sleep 2; shot 18_notes 1; back
tap "Kunlik maqsadlar"; sleep 2; shot 19_goals 1; back
tap "Odatlar"; sleep 2; shot 20_habits 1; back
tap "Suv ichish"; sleep 2; shot 21_water 1; back
swipe_up
tap "Pomodoro"; sleep 2; shot 22_pomodoro 1; back
tap "Xaridlar roʻyxati"; sleep 2; shot 23_shopping 1; back
tap "Tugʻilgan kunlar"; sleep 2; shot 24_birthdays 1; back
tap "Statistika"; sleep 2; shot 25_stats 2; back
swipe_up
tap "Sozlamalar"; sleep 2; shot 26_settings 1; back
tap "Bosh sahifa"; top
tap "Profil"; sleep 2; shot 27_profile 1; back

# ---- Haqiqiy eslatma: soatni REM_H:00:20 ga surish, "+10 daq" tugmasi, keyin yana +10 daq → "Bajarildi"
DEV_DATE=$(adb shell date +%Y-%m-%d | tr -d '\r')
mk_time() { python3 - "$DEV_DATE" "$REM_H" "$1" <<'EOF'
import sys, datetime
d = datetime.date.fromisoformat(sys.argv[1]); h = int(sys.argv[2]); m = int(sys.argv[3])
if h == 0: d = d + datetime.timedelta(days=1)
print(datetime.datetime(d.year, d.month, d.day, h, m, 20).strftime("%m%d%H%M%Y.%S"))
EOF
}
# Ilova fonda (bosh ekranga chiqilgan) — eslatma AlarmManager orqali kelishi kerak
adb shell input keyevent KEYCODE_HOME; sleep 2
adb shell date "$(mk_time 0)"
sleep 15
adb shell cmd statusbar expand-notifications
shot 30_reminder_notification 3
if tap "+10 daq"; then log "notification button '+10 daq' tapped"; else log "notification button '+10 daq' NOT found"; fi
sleep 3
adb shell cmd statusbar collapse
[ "$HAVE_SQL" = 1 ] && log "after snooze: $(sql "SELECT title, datetime(remindAt/1000,'unixepoch','+5 hours'), notifiedAt IS NOT NULL, completed FROM tasks WHERE title LIKE 'Uchrashuv%';")"
# Kechiktirilgan vaqt bazadan olinadi (tugma bosilgan soniyaga bog'liq) va undan 20 s keyinga suriladi
SNOOZE_AT=""
[ "$HAVE_SQL" = 1 ] && SNOOZE_AT=$(sql "SELECT remindAt FROM tasks WHERE title LIKE 'Uchrashuv%';")
if [ -n "$SNOOZE_AT" ]; then
  T2=$(python3 -c "import datetime as d; print(d.datetime.fromtimestamp(($SNOOZE_AT + 20000) / 1000, d.timezone(d.timedelta(hours=5))).strftime('%m%d%H%M%Y.%S'))")
else
  T2=$(mk_time 11)
fi
log "snoozed remindAt=$SNOOZE_AT -> device time $T2"
adb shell date "$T2"
FOUND=0
for i in $(seq 1 10); do
  sleep 4
  adb shell cmd statusbar expand-notifications; sleep 2
  if has "Bajarildi"; then FOUND=1; break; fi
done
shot 31_reminder_after_snooze 1
if [ "$FOUND" = 1 ] && tap "Bajarildi"; then log "notification button 'Bajarildi' tapped (snoozed reminder re-appeared)"; else log "notification button 'Bajarildi' NOT found"; fi
sleep 3
adb shell cmd statusbar collapse
[ "$HAVE_SQL" = 1 ] && log "after done: $(sql "SELECT title, completed FROM tasks WHERE title LIKE 'Uchrashuv%';")"
start_app 3
tap "Bosh sahifa" || true
swipe_up; swipe_up; shot 32_timeline_after_done 1
top

# ---- Budilnik ekrani
adb shell am start -n $PKG/.notify.AlarmActivity --el alarm_id 1 >/dev/null
shot 33_alarm_screen 4
tap "Oʻchirish" || back

# ---- Qayta yuklash: signallar tiklanishi
adb shell dumpsys alarm > "$OUT/alarms_before_reboot.txt"
python3 smoke_alarms.py "$OUT/alarms_before_reboot.txt" $PKG > "$OUT/alarms_before.list"
log "pending alarms before reboot: $(wc -l < "$OUT/alarms_before.list")"; cat "$OUT/alarms_before.list" | tee -a "$SUM"
log "== reboot"
adb reboot
wait_boot && log "boot completed"
adb root >/dev/null 2>&1; sleep 5; adb wait-for-device
sleep 25
adb shell dumpsys alarm > "$OUT/alarms_after_reboot.txt"
python3 smoke_alarms.py "$OUT/alarms_after_reboot.txt" $PKG > "$OUT/alarms_after.list"
log "pending alarms after reboot: $(wc -l < "$OUT/alarms_after.list")"; cat "$OUT/alarms_after.list" | tee -a "$SUM"
log "device clock after reboot: $(adb shell date | tr -d '\r')"
MISSING=$(comm -23 <(sort "$OUT/alarms_before.list") <(sort "$OUT/alarms_after.list"))
if [ -z "$MISSING" ]; then log "RESULT reboot: all pending alarms restored"; else log "RESULT reboot: MISSING after reboot:"; echo "$MISSING" | tee -a "$SUM"; fi
adb shell settings put global auto_time 0 || true

# ---- Rus tili + kunduzgi mavzu
start_app 5
tap "Bosh sahifa" || true
tap "Profil"; sleep 2; tap "Sozlamalar"; sleep 2
tap "Til"; sleep 1; tap "Русский"; sleep 5
tap "Тема"; sleep 1; tap "Светлая"; sleep 3
back; back
tap "Главная"; top; shot 40_home_ru_light 3
swipe_up; shot 41_home_ru_light_widgets 1
tap "Календарь"; shot 42_calendar_ru_light 3
tap "Ещё"; shot 43_more_ru_light 2
# Qaytarish: o'zbek, qorong'i
tap "Главная"; top; tap "Профиль"; sleep 2; tap "Настройки"; sleep 2
tap "Язык"; sleep 1; tap "Oʻzbekcha"; sleep 5
tap "Mavzu"; sleep 1; tap "Tungi"; sleep 3
back; back

# ---------------------------------------------------------------- 4) Unumdorlik
log "== 4) Performance (emulator, swiftshader — real qurilmada farq qiladi)"
for i in 1 2 3 4 5; do
  adb shell am force-stop $PKG; sleep 2
  adb shell am start -W -n $PKG/.MainActivity 2>/dev/null | grep -E "TotalTime|WaitTime" | tr '\n' ' ' | sed "s/^/cold start $i: /" | tee -a "$SUM"; echo | tee -a "$SUM"
  sleep 3
done
adb shell dumpsys gfxinfo $PKG reset >/dev/null
for i in 1 2 3; do swipe_up; done; for i in 1 2 3; do swipe_down; done
adb shell dumpsys gfxinfo $PKG > "$OUT/gfxinfo.txt"
grep -E "Total frames rendered|Janky frames|50th percentile|90th percentile|95th percentile|99th percentile" "$OUT/gfxinfo.txt" | tee -a "$SUM"
adb shell dumpsys meminfo $PKG > "$OUT/meminfo.txt"
grep -E "TOTAL PSS|TOTAL RSS|TOTAL:" "$OUT/meminfo.txt" | head -3 | tee -a "$SUM"
log "APK size: $(stat -c %s DINOVA.apk) bytes"

adb logcat -d > "$OUT/logcat.txt"
grep -E "FATAL EXCEPTION" -A 40 "$OUT/logcat.txt" > "$OUT/crashes.txt" || true
grep -E "AndroidRuntime|$PKG" "$OUT/logcat.txt" | grep -E " [EW] " | tail -200 > "$OUT/app_log.txt" || true
if [ -s "$OUT/crashes.txt" ]; then log "=== CRASH ==="; head -60 "$OUT/crashes.txt"; else log "No crashes"; fi

# ---- Yakuniy hisob: birorta muhim tekshiruv o'tmasa, job "failed" bo'ladi (natijalar baribir yoziladi)
FAILS=$(grep -cE "exit code: [1-9]|TASKS DIFFER|NOT found|MISSING after reboot|=== CRASH ===" "$SUM" || true)
grep -q "INSTALL_FAILED_UPDATE_INCOMPATIBLE" "$SUM" || FAILS=$((FAILS + 1))
[ "$(grep -c 'RESULT v[12].0: tasks identical' "$SUM")" = 2 ] || FAILS=$((FAILS + 1))
log "SMOKE FAILURES: $FAILS"
[ "$FAILS" = 0 ] || exit 1
exit 0
