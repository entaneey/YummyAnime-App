#!/bin/bash
# Обновляет встроенные списки блокировки в assets/
set -e
cd "$(dirname "$0")/.."
B=https://raw.githubusercontent.com/AdguardTeam
curl -sSfL -o /tmp/dns.txt $B/HostlistsRegistry/main/assets/filter_1.txt
curl -sSfL -o /tmp/base.txt $B/FiltersRegistry/master/filters/filter_2_Base/filter.txt
curl -sSfL -o /tmp/ru.txt $B/FiltersRegistry/master/filters/filter_1_Russian/filter.txt
python3 tools/lists.py
python3 tools/rules.py
