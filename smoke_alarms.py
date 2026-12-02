#!/usr/bin/env python3
"""`dumpsys alarm` chiqishidan paketning kutilayotgan signallarini ajratadi (smoke test uchun).

Har bir qator: "<amal> <ishga tushish vaqti, Asia/Tashkent>". Statistika va "Next wake" bloklari
hisobga olinmaydi — faqat haqiqiy navbatdagi signallar.
"""
import datetime
import re
import sys

TZ = datetime.timezone(datetime.timedelta(hours=5))


def main() -> None:
    path, pkg = sys.argv[1], sys.argv[2]
    lines = open(path, encoding="utf-8", errors="replace").read().splitlines()
    out = []
    for i, line in enumerate(lines):
        m = re.match(r"\s+(RTC_WAKEUP|RTC|ELAPSED_WAKEUP|ELAPSED) #\d+: Alarm\{\S+ type \d+ origWhen (\d+) .* " + re.escape(pkg) + r"\}", line)
        if not m:
            continue
        tag = "?"
        for nxt in lines[i + 1:i + 4]:
            t = re.search(r"tag=\*\w+\*:(\S+)", nxt)
            if t:
                tag = t.group(1).replace(pkg + ".action.", "")
                break
        when = int(m.group(2))
        if m.group(1).startswith("RTC"):
            stamp = datetime.datetime.fromtimestamp(when / 1000, TZ).strftime("%Y-%m-%d %H:%M:%S")
        else:
            stamp = f"elapsed+{when}"
        out.append(f"{tag} {stamp}")
    for o in sorted(set(out)):
        print(o)


if __name__ == "__main__":
    main()
