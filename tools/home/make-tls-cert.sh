#!/usr/bin/env bash
# Self-signed certificate for the LOCAL experiment server only (CN/SAN 127.0.0.1). It is not installed anywhere on the device:
# if the Home trusts it, that is itself a finding; if not, we learn that the client verifies certificates.
set -euo pipefail
D=/mnt/c/Users/ls791/Downloads/PacificLifeROM/work/home-local/tls
mkdir -p "$D"
openssl req -x509 -newkey rsa:2048 -nodes -keyout "$D/key.pem" -out "$D/cert.pem" -days 30 \
  -subj "/CN=127.0.0.1" -addext "subjectAltName=IP:127.0.0.1" 2>/dev/null
openssl x509 -in "$D/cert.pem" -noout -subject -enddate -ext subjectAltName | sed 's/^/   /'
