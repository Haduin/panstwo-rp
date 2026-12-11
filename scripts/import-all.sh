#!/usr/bin/env bash
# Pełny import danych do lokalnej bazy przez API backendu (tylko z localhost).
# Naraz działa jeden import (inaczej 409), więc po każdym przebiegu czekamy na jego koniec.
# Użycie: scripts/import-all.sh [adres API, domyślnie http://localhost:8080/api]
set -euo pipefail
API=${1:-http://localhost:8080/api}

run() {  # uruchamia przebieg i czeka na jego koniec
  echo ">>> $1"
  until [ "$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/import-runs?$1")" = 202 ]; do sleep 10; done
  sleep 2
  until curl -s "$API/import-runs" | python3 -c "import json,sys; r=json.load(sys.stdin)[0]; sys.exit(0 if r.get('finishedAt') else 1)"; do sleep 5; done
  curl -s "$API/import-runs" | python3 -c "import json,sys; r=json.load(sys.stdin)[0]; print('   rekordów:', r.get('recordCount'), '| błędów:', len(r['errors']))"
}

run "source=mps&term=10"                       # posłowie, kluby, komisje, głosowania
for y in 2023 2024 2025 2026; do
  run "source=sejm&term=10&year=$y"            # procesy, PDF-y druków (OSR, przedstawiciel Rządu), teksty projektów
done
run "source=eli&term=10"                       # ustawy, akty zmieniane i przywołane
run "source=government"                        # skład Rady Ministrów (M.P. od 2023)
for y in $(seq 2015 2026); do
  run "source=budget&year=$y"                  # budżet z Trezora (zamknięte lata: tylko grudzień)
done
