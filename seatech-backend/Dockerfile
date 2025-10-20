# Build stage
FROM eclipse-temurin:21-jdk AS builder

ARG MAVEN_SETTINGS=ci_settings.xml
ARG CI_JOB_TOKEN=token
ARG AUTH_TOKEN_HEADER_NAME=Job-Token

WORKDIR /app

COPY seatech-backend/mvnw .
COPY seatech-backend/.mvn .mvn
COPY seatech-backend/pom.xml .
COPY seatech-backend/lombok.config .
COPY ${MAVEN_SETTINGS} settings.xml

# dos2unix:
RUN sed -i -e 's/\r//g' mvnw

COPY seatech-backend/src ./src

RUN \
    --mount=type=cache,id=maven,target=/root/.m2 \
    ./mvnw -s settings.xml package -DskipTests -B

# Runtime stage
FROM eclipse-temurin:21-jdk

ENV MAX_RAM=600m
ENV DATASOURCE_URL=jdbc:postgresql://db-postgres-back-end:5432/seatech
ENV DATASOURCE_USERNAME=pgsql_user
ENV DATASOURCE_PASSWORD=s3cr3t_p@ssw0rd
ENV KEYCLOAK_BASE_URL=http://keycloak.seatech:8080
ENV KEYCLOAK_REALM=seatech
ENV KEYCLOAK_CLIENT_ID=seatech-resource-server
ENV KEYCLOAK_CLIENT_UUID=<client-uuid>
ENV KEYCLOAK_CLIENT_SECRET=<client-secret>
ENV FRONTEND_URL=http://localhost:4200
ENV PRODUCTION_DEPLOYMENT=false
ENV VESSELFINDER_API_KEY=<vesselfinder-api-key>
ENV VESSELFINDER_AIS_POLLING=false
ENV VESSELFINDER_AIS_POOLING_INTERVAL_MINUTES=15
ENV CLIENT_PORT_LOCODE=<client-port-locode>
ENV SMTP_HOST=localhost
ENV SMTP_PORT=587
ENV SMTP_USERNAME=<username>
ENV SMTP_PASSWORD=<password>
ENV SMTP_AUTH=true
ENV SMTP_ENABLE_STARTTLS=true
ENV EMAIL_FROM_ADDRESS=<address>
ENV EMAIL_FROM_PERSONAL=<personal>
ENV EMAIL_NOTIFICATION_ENABLED=false
ENV PORT_CONTACT_EMAIL=<contact-email>
ENV PORT_EMAIL_NOTIFICATION_ENABLED=false
ENV PORT_TIMEZONE_ID=Europe/Paris
ENV PORT_NAME=neverland-port
ENV GRAPH_API_TENANT_ID=<tenant-id>
ENV GRAPH_API_CLIENT_ID=<client-id>
ENV GRAPH_API_CLIENT_SECRET=<client-secret>
ENV GRAPH_API_SENDER=<sender>
ENV GRAPH_API_ENABLED=false

COPY --from=builder /app/target/seatech-backend-0.0.1-SNAPSHOT.jar app.jar

ENTRYPOINT java \
  -XX:MaxRAM=$MAX_RAM \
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
  -Dseatech.email-notification-enabled=$EMAIL_NOTIFICATION_ENABLED \
  -Dseatech.port-timezone-id=$PORT_TIMEZONE_ID \
  -Dseatech.port-name=$PORT_NAME \
  -Dvesselfinder.api.key=$VESSELFINDER_API_KEY \
  -Dvesselfinder.api.ais-polling=$VESSELFINDER_AIS_POLLING \
  -Dvesselfinder.api.ais-polling-interval-minutes=$VESSELFINDER_AIS_POOLING_INTERVAL_MINUTES \
  -Dvesselfinder.api.client-port-locode=$CLIENT_PORT_LOCODE \
  -jar /app.jar
