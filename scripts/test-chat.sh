#!/bin/bash
URL=${1:-http://localhost:9999/EBANKBOT-SERVICE}/chat
IMANE="Authorization: Bearer $(bash scripts/token.sh imane)"
CONS="Authorization: Bearer $(bash scripts/token.sh conseiller)"

echo "sans connexion : $(curl -s -o /dev/null -w '%{http_code}' "$URL")  (attendu 401)"
echo "imane          : $(curl -s -o /dev/null -w '%{http_code}' "$URL" -H "$IMANE")  (attendu 403)"
echo "conseiller, liste des clients :"
curl -s -G "$URL" --data-urlencode "query=Donne la liste des clients" -H "$CONS" -w '\n   -> code %{http_code}\n'