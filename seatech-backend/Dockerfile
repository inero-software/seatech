# Build stage
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /app

COPY seatech-backend/mvnw .
COPY seatech-backend/.mvn .mvn
COPY seatech-backend/pom.xml .
COPY seatech-backend/lombok.config .
COPY seatech-backend/local-maven-repo ./local-maven-repo

# dos2unix:
RUN sed -i -e 's/\r//g' mvnw

COPY seatech-backend/src ./src

RUN \
  --mount=type=cache,id=maven,target=/root/.m2 \
  ./mvnw package -DskipTests -B

# Runtime stage
FROM eclipse-temurin:21-jdk

# Selenium dependencies
RUN apt-get update && apt-get install -y \
    ca-certificates \
    fonts-liberation \
    libasound2t64 \
    libatk-bridge2.0-0 \
    libatk1.0-0 \
    libcups2 \
    libdbus-1-3 \
    libdrm2 \
    libgbm1 \
    libgtk-3-0 \
    libnspr4 \
    libnss3 \
    libx11-xcb1 \
    libxcomposite1 \
    libxdamage1 \
    libxfixes3 \
    libxrandr2 \
    xdg-utils \
    --no-install-recommends \
 && rm -rf /var/lib/apt/lists/*

ENV MAX_RAM_PERCENTAGE=60.0

##### DATABASE CONFIGURATION #####
ENV DATASOURCE_URL=jdbc:postgresql://db-postgres-back-end:5432/seatech
ENV DATASOURCE_USERNAME=pgsql_user
ENV DATASOURCE_PASSWORD=s3cr3t_p@ssw0rd

##### KEYCLOAK CONFIGURATION #####
ENV KEYCLOAK_BASE_URL=http://keycloak.seatech:8080
ENV KEYCLOAK_REALM=seatech
ENV KEYCLOAK_CLIENT_ID=seatech-resource-server
ENV KEYCLOAK_CLIENT_UUID=<client-uuid>
ENV KEYCLOAK_CLIENT_SECRET=<client-secret>

##### APPLICATION CONFIG #####
ENV FRONTEND_URL=http://localhost:4200
ENV PRODUCTION_DEPLOYMENT=false
ENV VESSELFINDER_API_KEY=<vesselfinder-api-key>
ENV VESSELFINDER_AIS_POLLING=false
ENV VESSELFINDER_AIS_POOLING_INTERVAL_MINUTES=15
ENV CLIENT_PORT_LOCODE=<client-port-locode>
ENV VESSELFINDER_ANCHORAGE_PARAM=<anchorage-param>

##### SMTP AND EMAILS #####
ENV SMTP_HOST=localhost
ENV SMTP_PORT=587
ENV SMTP_USERNAME=<username>
ENV SMTP_PASSWORD=<password>
ENV SMTP_AUTH=true
ENV SMTP_ENABLE_STARTTLS=true
ENV EMAIL_FROM_ADDRESS=<address>
ENV EMAIL_FROM_PERSONAL=<personal>
ENV EMAIL_NOTIFICATION_ENABLED=false

##### PORT DATA #####
ENV PORT_CONTACT_EMAIL=<contact-email>
ENV PORT_EMAIL_NOTIFICATION_ENABLED=false
ENV IGNORE_PERSONAL_EMAILS_TO_PORT_STAFF=false
ENV PORT_TIMEZONE_ID=Europe/Copenhagen
ENV PORT_NAME=neverland-port

##### GRAPH API #####
ENV GRAPH_API_TENANT_ID=<tenant-id>
ENV GRAPH_API_CLIENT_ID=<client-id>
ENV GRAPH_API_CLIENT_SECRET=<client-secret>
ENV GRAPH_API_SENDER=<sender>
ENV GRAPH_API_ENABLED=false

##### VESSELFINDER WARNING EMAILS #####
ENV VESSELFINDER_CAN_SEND_ACTUAL_WARNING_EMAILS=false
ENV VESSELFINDER_CREDITS_WARNING_EMAIL_ADDRESSES=

##### S3 BUCKET CONFIG #####
ENV S3_ACCESS_KEY=minioadmin
ENV S3_SECRET_KEY=minioadmin
ENV S3_ENDPOINT=http://minio:9000
ENV S3_REGION=us-east-1
ENV S3_BUCKET_NAME=seatech

##### FEATURES #####
# Default ETD
ENV F_DEFAULT_ETD=false
ENV F_DEFAULT_ETD_PLUS_DAYS=0
ENV F_DEFAULT_ETD_TIME_RELATIVE=true
ENV F_DEFAULT_ETD_HOUR=0
ENV F_DEFAULT_ETD_MINUTE=30

ENV F_CALCULATE_DAYS_BY_HOURS=false

# Optional and default form fields
ENV F_LAST_PORT_OPTIONAL=false
ENV F_NEXT_PORT_OPTIONAL=false
ENV F_DEFAULT_CARGO_OPERATIONS=
ENV F_DEFAULT_CALL_PURPOSE=

# Maps
ENV F_SEND_MAP_SCREENSHOT_IN_EMAIL_AFTER_CONFIRM=false

# Documents
ENV F_DOCUMENTS_ENABLED=true
ENV F_MAX_DOC_SIZE=10MB
ENV F_MAX_TOTAL_DOCS_SIZE=50MB
ENV F_ALLOWED_DOC_EXTENSIONS=pdf,doc,docx,xls,xlsx,zip

COPY --from=builder /app/target/seatech-backend-0.0.1-SNAPSHOT.jar app.jar

ENTRYPOINT java \
  -XX:MaxRAMPercentage=$MAX_RAM_PERCENTAGE \
  -Dspring.datasource.url=$DATASOURCE_URL \
  -Dspring.datasource.username=$DATASOURCE_USERNAME \
  -Dspring.datasource.password=$DATASOURCE_PASSWORD \
  -Dspring.mail.host=$SMTP_HOST \
  -Dspring.mail.port=$SMTP_PORT \
  -Dspring.mail.username=$SMTP_USERNAME \
  -Dspring.mail.password=$SMTP_PASSWORD \
  -Dspring.mail.properties.mail.smtp.auth=$SMTP_AUTH \
  -Dspring.mail.properties.mail.smtp.starttls.enable=$SMTP_ENABLE_STARTTLS \
  -Dspring.security.oauth2.client.registration.keycloak.client-id=$KEYCLOAK_CLIENT_ID \
  -Dspring.security.oauth2.client.registration.keycloak.client-secret=$KEYCLOAK_CLIENT_SECRET \
  -Demail.notification.reply.from.address=$EMAIL_FROM_ADDRESS \
  -Demail.notification.reply.from.personal=$EMAIL_FROM_PERSONAL \
  -Dgraphapi.email.notification.tenant-id=$GRAPH_API_TENANT_ID \
  -Dgraphapi.email.notification.client-id=$GRAPH_API_CLIENT_ID \
  -Dgraphapi.email.notification.client-secret=$GRAPH_API_CLIENT_SECRET \
  -Dgraphapi.email.notification.sender=$GRAPH_API_SENDER \
  -Dgraphapi.email.notification.enabled=$GRAPH_API_ENABLED \
  -Dseatech.keycloak-base-url=$KEYCLOAK_BASE_URL \
  -Dseatech.keycloak-realm=$KEYCLOAK_REALM \
  -Dseatech.keycloak-client-uuid=$KEYCLOAK_CLIENT_UUID \
  -Dseatech.front-end-url=$FRONTEND_URL \
  -Dseatech.production-deployment=$PRODUCTION_DEPLOYMENT \
  -Dseatech.port-contact-email=$PORT_CONTACT_EMAIL \
  -Dseatech.port-email-notification-enabled=$PORT_EMAIL_NOTIFICATION_ENABLED \
  -Dseatech.ignore-personal-emails-to-port-staff=$IGNORE_PERSONAL_EMAILS_TO_PORT_STAFF \
  -Dseatech.email-notification-enabled=$EMAIL_NOTIFICATION_ENABLED \
  -Dseatech.port-timezone-id=$PORT_TIMEZONE_ID \
  -Dseatech.port-name=$PORT_NAME \
  -Dvesselfinder.api.key=$VESSELFINDER_API_KEY \
  -Dvesselfinder.api.ais-polling=$VESSELFINDER_AIS_POLLING \
  -Dvesselfinder.api.ais-polling-interval-minutes=$VESSELFINDER_AIS_POOLING_INTERVAL_MINUTES \
  -Dvesselfinder.api.client-port-locode=$CLIENT_PORT_LOCODE \
  -Dvesselfinder.api.anchorage-param=$VESSELFINDER_ANCHORAGE_PARAM \
  -Dvesselfinder.api.can-send-actual-warning-emails=$VESSELFINDER_CAN_SEND_ACTUAL_WARNING_EMAILS \
  -Dvesselfinder.api.credits-warning-email-addresses=$VESSELFINDER_CREDITS_WARNING_EMAIL_ADDRESSES \
  -Dseatech.bucket-access-key=$S3_ACCESS_KEY \
  -Dseatech.bucket-secret-key=$S3_SECRET_KEY \
  -Dseatech.bucket-endpoint=$S3_ENDPOINT \
  -Dseatech.bucket-region=$S3_REGION \
  -Dseatech.bucket-name=$S3_BUCKET_NAME \
  -Dseatech.features.default-etd=$F_DEFAULT_ETD \
  -Dseatech.features.default-etd-plus-days=$F_DEFAULT_ETD_PLUS_DAYS \
  -Dseatech.features.default-etd-hour=$F_DEFAULT_ETD_HOUR \
  -Dseatech.features.default-etd-minute=$F_DEFAULT_ETD_MINUTE \
  -Dseatech.features.calculate-days-by-hours=$F_CALCULATE_DAYS_BY_HOURS \
  -Dseatech.features.last-port-optional=$F_LAST_PORT_OPTIONAL \
  -Dseatech.features.next-port-optional=$F_NEXT_PORT_OPTIONAL \
  -Dseatech.features.default-cargo-operations=$F_DEFAULT_CARGO_OPERATIONS \
  -Dseatech.features.default-call-purpose=$F_DEFAULT_CALL_PURPOSE \
  -Dseatech.features.send-map-screenshot-in-email-after-confirm=$F_SEND_MAP_SCREENSHOT_IN_EMAIL_AFTER_CONFIRM \
  -Dseatech.features.documents.enable-document-upload=$F_DOCUMENTS_ENABLED \
  -Dseatech.features.documents.max-document-size=$F_MAX_DOC_SIZE \
  -Dseatech.features.documents.max-total-documents-size=$F_MAX_TOTAL_DOCS_SIZE \
  -Dseatech.features.documents.allowed-document-extensions=$F_ALLOWED_DOC_EXTENSIONS \
  -jar /app.jar
