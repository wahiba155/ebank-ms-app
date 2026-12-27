#!/bin/bash
# Renvoie dans Kafka une decision deja traitee, avec le meme eventId
KAFKA="docker compose exec -T kafka sh -c"
EVENT=$($KAFKA "cd /opt/kafka/bin && ./kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic credit-events --from-beginning --timeout-ms 8000 2>/dev/null" \
  | grep CREDIT_DECIDED | tail -1)
[ -n "$EVENT" ] || { echo "Aucune decision trouvee dans Kafka."; exit 1; }
KEY=$(echo "$EVENT" | sed -E 's/.*"reference":"([^"]+)".*/\1/')
echo "Rejeu de : $EVENT"
echo "$KEY|$EVENT" | $KAFKA "cd /opt/kafka/bin && ./kafka-console-producer.sh --bootstrap-server localhost:9092 --topic credit-events --property parse.key=true --property key.separator='|'"
echo "Evenement renvoye."