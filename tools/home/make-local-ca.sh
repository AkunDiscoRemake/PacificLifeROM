#!/usr/bin/env bash
# A NAME-CONSTRAINED local CA for the on-device environment server, plus a server certificate it signs.
#
# The CA may only vouch for the IP address 127.0.0.1 (X.509 nameConstraints, marked critical). A certificate for any
# other name that chains to it is rejected by OpenSSL and by Java's PKIX validator. So even if this CA's private key
# leaked, it could not be used to impersonate a real site to the headset.
#
# The CA private key stays in work/home-local/ca/ (git-ignored). Only ca.crt would ever be put on a device.
# usage: make-local-ca.sh        (writes to work/home-local/ca/)
set -euo pipefail
D=/mnt/c/Users/ls791/Downloads/PacificLifeROM/work/home-local/ca
rm -rf "$D"; mkdir -p "$D"; cd "$D"

cat > ca.cnf <<'EOF'
[req]
distinguished_name = dn
x509_extensions = v3_ca
prompt = no
[dn]
CN = PacificLifeROM Local Environments CA (127.0.0.1 only)
O = PacificLifeROM
[v3_ca]
basicConstraints = critical, CA:TRUE, pathlen:0
keyUsage = critical, keyCertSign, cRLSign
subjectKeyIdentifier = hash
# X.509 name constraints are PER NAME TYPE (RFC 5280): constraining only IPs leaves DNS names completely unconstrained,
# which an earlier draft of this file did, and the rejection test below caught it (graph.oculus.com was accepted).
# Every type that could name a server is therefore pinned to loopback or to a domain that can never exist (.invalid).
nameConstraints = critical, permitted;IP:127.0.0.1/255.255.255.255, permitted;IP:0:0:0:0:0:0:0:1/FFFF:FFFF:FFFF:FFFF:FFFF:FFFF:FFFF:FFFF, permitted;DNS:pacific-local.invalid, permitted;email:pacific-local.invalid, permitted;URI:pacific-local.invalid
EOF
openssl req -x509 -newkey rsa:3072 -nodes -keyout ca.key -out ca.crt -days 3650 -config ca.cnf -sha256 2>/dev/null

cat > srv.cnf <<'EOF'
[req]
distinguished_name = dn
prompt = no
[dn]
# OpenSSL checks a CN that looks like a host name against the CA's DNS constraint, so the CN must itself be a permitted
# name. The client matches the address through the subjectAltName IP below, not through the CN.
CN = pacific-local.invalid
[v3_srv]
basicConstraints = CA:FALSE
keyUsage = critical, digitalSignature, keyEncipherment
extendedKeyUsage = serverAuth
subjectAltName = IP:127.0.0.1
EOF
openssl req -newkey rsa:2048 -nodes -keyout key.pem -out srv.csr -config srv.cnf 2>/dev/null
openssl x509 -req -in srv.csr -CA ca.crt -CAkey ca.key -CAcreateserial -out cert.pem -days 825 -sha256 -extfile srv.cnf -extensions v3_srv 2>/dev/null

echo "== the CA, as it would be installed"
openssl x509 -in ca.crt -noout -subject -enddate -ext nameConstraints,basicConstraints | sed 's/^/   /'
echo "== 1. the server cert for 127.0.0.1 must VALIDATE against the CA"
openssl verify -CAfile ca.crt cert.pem | sed 's/^/   /'
echo "== 2. certs for OTHER names signed by the same CA must all be REJECTED (name constraints)"
for SAN in "DNS:graph.oculus.com" "DNS:google.com" "DNS:localhost" "IP:8.8.8.8" "IP:192.168.0.10" "email:a@b.com"; do
  cat > evil.cnf <<EOF
[req]
distinguished_name = dn
prompt = no
[dn]
CN = evil
[v3_e]
basicConstraints = CA:FALSE
extendedKeyUsage = serverAuth
subjectAltName = $SAN
EOF
  openssl req -newkey rsa:2048 -nodes -keyout evil.key -out evil.csr -config evil.cnf 2>/dev/null
  openssl x509 -req -in evil.csr -CA ca.crt -CAkey ca.key -CAcreateserial -out evil.pem -days 30 -sha256 -extfile evil.cnf -extensions v3_e 2>/dev/null
  VERDICT="$(openssl verify -CAfile ca.crt evil.pem 2>&1 || true)"
  if echo "$VERDICT" | grep -q "permitted subtree violation"; then echo "   $SAN -> REJECTED (permitted subtree violation)"
  else echo "   $SAN -> NOT REJECTED: $VERDICT"; echo "   STOP: the constraint does not hold"; exit 1; fi
done
rm -f evil.key evil.csr evil.pem evil.cnf srv.csr ca.srl
echo "== file name Android 7 / OpenSSL hash-dir would use for the CA"
echo "   $(openssl x509 -subject_hash_old -noout -in ca.crt).0"
echo "   $(openssl x509 -subject_hash -noout -in ca.crt).0   (new-style hash, for reference)"
