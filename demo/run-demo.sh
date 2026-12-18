#!/usr/bin/env bash
# Runs the three demo migrations against a running app and prints the verdicts.
# Usage: API_PASSWORD=change_me_api ./demo/run-demo.sh
set -euo pipefail
BASE="${BASE_URL:-http://localhost:8080}"
USER="${API_USERNAME:-admin}"
PASS="${API_PASSWORD:-change_me_api}"
DIR="$(cd "$(dirname "$0")" && pwd)"

for file in 1-safe.sql 2-risky.sql 3-breaking.sql; do
  echo "=== $file"
  response=$(curl -sS -u "$USER:$PASS" -H "X-Rehearsal-Client: demo" \
      -F "migration=@$DIR/$file" -F "workload=@$DIR/workload.sql" "$BASE/api/rehearsals")
  id=$(echo "$response" | sed -n 's/.*"id": *\([0-9]*\).*/\1/p')
  if [ -z "$id" ]; then echo "Upload failed: $response"; exit 1; fi
  echo "Submitted as run $id, waiting..."
  while true; do
    detail=$(curl -sS -u "$USER:$PASS" "$BASE/api/rehearsals/$id")
    status=$(echo "$detail" | grep -o '"status": *"[A-Z]*"' | head -1 | cut -d'"' -f4)
    [ "$status" = "COMPLETED" ] || [ "$status" = "FAILED" ] && break
    sleep 3
  done
  verdict=$(echo "$detail" | grep -o '"verdict": *"[A-Z]*"' | head -1 | cut -d'"' -f4 || true)
  echo "Status: $status   Verdict: ${verdict:-none}"
  echo "Report: $BASE/reports/$id"
done
