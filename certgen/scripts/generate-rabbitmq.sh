mkdir -p output/rabbitmq
cd output/rabbitmq || exit
echo -e "GENERATING RABBITMQ CERTS\n"

echo -e "Generating rabbitmq server private key..."
openssl genrsa -out "rabbitmq-server-key.pem" 4096
# RabbitMQ drops privileges to the non-root `rabbitmq` user before reading keyfile from the :ro bind mount
chmod 644 "rabbitmq-server-key.pem"

echo -e "Generating rabbitmq server CSR..."
openssl req -new -key "rabbitmq-server-key.pem" -out "rabbitmq-server.csr" -subj "/CN=rabbitmq"

cat > "rabbitmq-server.ext" <<EOF
basicConstraints=CA:FALSE
keyUsage=critical,digitalSignature,keyEncipherment
extendedKeyUsage=serverAuth
subjectAltName=DNS:rabbitmq,DNS:localhost,IP:127.0.0.1
EOF

echo -e "Signing rabbitmq server certificate..."
openssl x509 -req -days 365 -in "rabbitmq-server.csr" \
  -CA ../ca/ca-cert.pem \
  -CAkey ../ca/ca-key.pem \
  -CAcreateserial \
  -out "rabbitmq-server-cert.pem" \
  -extfile "rabbitmq-server.ext"

echo -e "RABBITMQ SERVER CERT DONE!\n"