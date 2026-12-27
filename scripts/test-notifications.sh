#!/bin/bash
API=${1:-http://localhost:9999/NOTIFICATION-SERVICE}

lire() {
  echo "$1 (attendu : $2)"
  curl -s -w '\n   -> code %{http_code}\n' "$API/notifications" -H "Authorization: Bearer $(bash scripts/token.sh $1)"
}

lire imane "200 et ses notifications"
lire yassine "200 et une liste vide"
lire conseiller "403"