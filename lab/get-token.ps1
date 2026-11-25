# Prints an access token for the OMS gateway (client-credentials grant).
# Usage (PowerShell):  $env:TOKEN = ./lab/get-token.ps1
$kc = if ($env:KC) { $env:KC } else { "http://localhost:8181" }
$r = Invoke-RestMethod -Method Post `
  -Uri "$kc/realms/spring-boot-microservices-realm/protocol/openid-connect/token" `
  -Body @{ grant_type = "client_credentials"; client_id = "oms-lab"; client_secret = "oms-lab-secret" }
$r.access_token
