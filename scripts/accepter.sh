#!/bin/bash
# Usage : bash scripts/accepter.sh CR-2026-XXXXXXXX
curl -s -X POST "http://localhost:9999/CREDIT-SERVICE/credits/$1/decision" \
  -H "Authorization: Bearer $(bash scripts/token.sh conseiller)" \
  -H "Content-Type: application/json" \
  -d '{"accepted":true,"reason":"Dossier complet"}'
echo