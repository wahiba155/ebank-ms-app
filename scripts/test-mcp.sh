#!/bin/bash
URL=http://localhost:8059/mcp
TOKEN=$(curl -s http://localhost:8080/realms/ebank/protocol/openid-connect/token \
  -d grant_type=client_credentials -d client_id=ebank-bot -d client_secret=dev-bot-secret \
  | sed -E 's/.*"access_token":"([^"]+)".*/\1/')

mcp() { curl -s -i -m 10 -X POST "$URL" -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -H "Accept: application/json, text/event-stream" "$@"; }

echo "Jeton du bot : ${TOKEN:0:20}..."

REPONSE=$(mcp -d '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"test","version":"1"}}}')
echo "1. Connexion MCP : $(echo "$REPONSE" | head -1)"
SESSION=$(echo "$REPONSE" | tr -d '\r' | grep -i '^mcp-session-id:' | cut -d' ' -f2)

mcp -H "Mcp-Session-Id: $SESSION" -d '{"jsonrpc":"2.0","method":"notifications/initialized"}' > /dev/null
echo "2. Outils disponibles :"
mcp -H "Mcp-Session-Id: $SESSION" -d '{"jsonrpc":"2.0","id":2,"method":"tools/list"}' \
  | grep -oE '"name":"(linkTelegramAccount|getLinkedClient|submitCreditRequest)"'