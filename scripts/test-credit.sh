#!/bin/bash
API=${1:-http://localhost:9999/CREDIT-SERVICE}
JSON="Content-Type: application/json"
IMANE="Authorization: Bearer $(bash scripts/token.sh imane)"
YASSINE="Authorization: Bearer $(bash scripts/token.sh yassine)"
CONS="Authorization: Bearer $(bash scripts/token.sh conseiller)"

verifier() {   # verifier CODE_ATTENDU "description" arguments_curl...
  local attendu=$1 texte=$2; shift 2
  local sortie; sortie=$(curl -s -w '\n%{http_code}' "$@")
  CODE=${sortie##*$'\n'}; CORPS=${sortie%$'\n'*}
  if [ "$CODE" = "$attendu" ]; then echo "OK     $CODE  $texte"
  else echo "ECHEC  $CODE (attendu $attendu)  $texte  $CORPS"; fi
}

verifier 201 "Imane depose une demande" -X POST "$API/credits" -H "$IMANE" -H "$JSON" -d '{"amount":20000,"durationMonths":24}'
REF=$(echo "$CORPS" | sed -E 's/.*"reference":"([^"]+)".*/\1/')
[ "$CODE" = 201 ] || { echo "Arret : aucune demande creee."; exit 1; }
echo "       Reference : $REF"
verifier 400 "Montant trop faible refuse" -X POST "$API/credits" -H "$IMANE" -H "$JSON" -d '{"amount":10,"durationMonths":24}'
verifier 401 "Acces sans connexion refuse" "$API/credits/mine"
verifier 200 "Imane voit ses demandes" "$API/credits/mine" -H "$IMANE"
verifier 403 "Yassine ne peut pas lire la demande d'Imane" "$API/credits/$REF" -H "$YASSINE"
verifier 200 "Le conseiller peut lire la demande" "$API/credits/$REF" -H "$CONS"
verifier 403 "Imane ne peut pas accepter sa demande" -X POST "$API/credits/$REF/decision" -H "$IMANE" -H "$JSON" -d '{"accepted":true,"reason":"test"}'