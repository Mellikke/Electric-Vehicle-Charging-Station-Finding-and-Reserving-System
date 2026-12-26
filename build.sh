#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"

echo ">> React build ediliyor"
(cd frontend && npm install && npm run build)

echo ">> Spring Boot jar paketleniyor"
(cd backend && ./mvnw -q clean package -DskipTests)

echo ">> Hazır: backend/target/backend-0.0.1-SNAPSHOT.jar"
