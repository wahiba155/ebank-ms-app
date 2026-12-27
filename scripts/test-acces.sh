#!/bin/bash
API=http://localhost:9999/CREDIT-SERVICE
IMANE="Authorization: Bearer $(bash scripts/token.sh imane)"
YASSINE="Authorization: Bearer $(bash scripts/token.sh yassine)"
code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }

REF=$(curl -s "$API/credits/mine" -H "$IMANE" | grep -o '"reference":"[^"]*"' | head -1 | cut -d'"' -f4)
echo "Demande d'Imane : $REF"
echo "Yassine consulte cette demande       : $(code "$API/credits/$REF" -H "$YASSINE")  (attendu 403)"
echo "Imane ouvre le tableau de bord       : $(code "$API/credits/dashboard" -H "$IMANE")  (attendu 403)"
echo "Imane prend une decision             : $(code -X POST "$API/credits/$REF/decision" -H "$IMANE" -H "Content-Type: application/json" -d '{"accepted":true,"reason":"test"}')  (attendu 403)"