#!/bin/bash
# Affiche tous les evenements de credit : reference | message
docker compose exec -T kafka sh -c "cd /opt/kafka/bin && ./kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic credit-events --from-beginning --timeout-ms 8000 --property print.key=true --property key.separator=' | ' 2>/dev/null"