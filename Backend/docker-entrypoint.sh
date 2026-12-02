#!/bin/sh
set -eu
echo "[docker-entrypoint] Verificando PostgreSQL mediante JDBC..."
java -cp '/app/probe/classes:/app/probe/lib/*' ContainerProbe db
echo "[docker-entrypoint] Iniciando Spring Boot..."
exec java -jar /app/app.jar
