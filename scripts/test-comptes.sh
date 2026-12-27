#!/bin/bash
GW=${1:-http://localhost:9999}
IMANE="Authorization: Bearer $(bash scripts/token.sh imane)"
CONS="Authorization: Bearer $(bash scripts/token.sh conseiller)"

code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }

for URL in "$GW/EBANK-SERVICE/accounts" "$GW/CUSTOMER-SERVICE/customers"; do
  echo "$URL"
  echo "   sans connexion : $(code "$URL")  (attendu 401)"
  echo "   imane          : $(code "$URL" -H "$IMANE")  (attendu 403)"
  echo "   conseiller     : $(code "$URL" -H "$CONS")  (attendu 200)"
done

ID=$(curl -s "$GW/EBANK-SERVICE/accounts" -H "$CONS" | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)
echo "Detail d'un compte, le nom du client doit apparaitre :"
curl -s "$GW/EBANK-SERVICE/accounts/$ID" -H "$CONS"; echo