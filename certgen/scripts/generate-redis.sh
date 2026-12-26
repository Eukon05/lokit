mkdir -p output/redis
cd output/redis || exit
echo -e "GENERATING REDIS CERTS\n"

echo -e "Generating redis server private key..."
openssl genrsa -out "redis-server-key.pem" 4096
chmod 644 "redis-server-key.pem"

echo -e "Generating redis server CSR..."
openssl req -new -key "redis-server-key.pem" -out "redis-server.csr" -subj "/CN=redis"

cat > "redis-server.ext" <<EOF
basicConstraints=CA:FALSE
keyUsage=critical,digitalSignature,keyEncipherment
extendedKeyUsage=serverAuth
subjectAltName=DNS:redis,DNS:localhost,IP:127.0.0.1
EOF

echo -e "Signing redis server certificate..."
openssl x509 -req -days 365 -in "redis-server.csr" \
  -CA ../ca/ca-cert.pem \
  -CAkey ../ca/ca-key.pem \
  -CAcreateserial \
  -out "redis-server-cert.pem" \
  -extfile "redis-server.ext"

echo -e "REDIS SERVER CERT DONE!\n"