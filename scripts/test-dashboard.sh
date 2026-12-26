#!/bin/bash
API=${1:-http://localhost:9999/CREDIT-SERVICE}
JSON="Content-Type: application/json"
IMANE="Authorization: Bearer $(bash scripts/token.sh imane)"
CONS="Authorization: Bearer $(bash scripts/token.sh conseiller)"

echo "1. Avant :"
curl -s "$API/credits/dashboard" -H "$CONS"; echo

REF=$(curl -s -X POST "$API/credits" -H "$IMANE" -H "$JSON" -d '{"amount":30000,"durationMonths":36}' \
  | sed -E 's/.*"reference":"([^"]+)".*/\1/')
echo "2. Imane depose $REF, le conseiller l'accepte :"
sleep 3
curl -s -X POST "$API/credits/$REF/decision" -H "$CONS" -H "$JSON" -d '{"accepted":true,"reason":"Revenus suffisants"}'; echo

echo "3. Apres :"
curl -s "$API/credits/dashboard" -H "$CONS"; echo

echo "4. Janvier 2020, tout doit etre a 0 :"
curl -s "$API/credits/dashboard?from=2020-01-01&to=2020-01-31" -H "$CONS"; echo

echo "5. Imane sur le tableau de bord, 403 attendu :"
curl -s -o /dev/null -w '%{http_code}\n' "$API/credits/dashboard" -H "$IMANE"