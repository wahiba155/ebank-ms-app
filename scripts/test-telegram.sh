#!/bin/bash
GW=http://localhost:9999/CREDIT-SERVICE
IMANE="Authorization: Bearer $(bash scripts/token.sh imane)"
CONS="Authorization: Bearer $(bash scripts/token.sh conseiller)"

echo "1. Imane demande un code (attendu 200) :"
curl -s -X POST "$GW/telegram/link-code" -H "$IMANE" -w '\n   -> code %{http_code}\n'

echo "2. Imane est-elle deja associee ? (attendu false) :"
curl -s "$GW/telegram/link" -H "$IMANE" -w '\n   -> code %{http_code}\n'

echo "3. Le conseiller demande un code (attendu 403) :"
curl -s -o /dev/null -w '   -> code %{http_code}\n' -X POST "$GW/telegram/link-code" -H "$CONS"

echo "4. Imane essaie d'utiliser MCP a la place du bot (attendu 403) :"
curl -s -o /dev/null -w '   -> code %{http_code}\n' -X POST http://localhost:8059/mcp -H "$IMANE"