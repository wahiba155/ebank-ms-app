#!/bin/bash
# Usage : TOKEN=$(bash scripts/token.sh imane)
# Comptes de démonstration : le mot de passe est égal au nom d'utilisateur.
curl -s http://localhost:8080/realms/ebank/protocol/openid-connect/token \
  -d grant_type=password -d client_id=ebank-cli \
  -d username="$1" -d password="$1" \
  | sed -E 's/.*"access_token":"([^"]+)".*/\1/'