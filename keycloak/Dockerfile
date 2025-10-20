ARG BASE_IMAGE_TAG=26.2.1_inero3

### Build container
FROM registry.devel.inero.com.pl/commons/commons-keycloak:$BASE_IMAGE_TAG as builder

ENV KC_HEALTH_ENABLED=true
ENV KC_METRICS_ENABLED=true
ENV KC_FEATURES=token-exchange
ENV KC_DB=postgres

# Install custom providers
# COPY ... /opt/keycloak/providers/...

# Copy custom themes
RUN mkdir -p /opt/keycloak/themes/seatech
COPY --chown=keycloak:keycloak themes/seatech /opt/keycloak/themes/seatech/

RUN touch -m --date=@1743465600 /opt/keycloak/*

# Build an optimized server runtime
RUN /opt/keycloak/bin/kc.sh build


### Runtime container
FROM registry.devel.inero.com.pl/commons/commons-keycloak:$BASE_IMAGE_TAG

COPY --from=builder /opt/keycloak/ /opt/keycloak/
WORKDIR /opt/keycloak

# database connection string and credentials
ENV KC_DB=postgres

ENTRYPOINT ["/opt/keycloak/bin/kc.sh"]
