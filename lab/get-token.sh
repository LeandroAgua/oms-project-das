#!/usr/bin/env bash
# Prints an access token for the OMS gateway (client-credentials grant).
# Usage: export TOKEN=$(./lab/get-token.sh)
set -euo pipefail
KC=${KC:-http://localhost:8181}
curl -s -X POST "$KC/realms/spring-boot-microservices-realm/protocol/openid-connect/token" \
  -d grant_type=client_credentials \
  -d client_id=oms-lab \
  -d client_secret=oms-lab-secret \
  | sed -E 's/.*"access_token":"([^"]+)".*/\1/'
