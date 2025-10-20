# Build stage
FROM node:20 AS builder

ARG ANGULAR_BUILD_CONFIGURATION=production
ARG DIST_PATH=seatech-frontend
WORKDIR /app

COPY package*.json ./

RUN npm ci

COPY . .

RUN npm run build -- --configuration $ANGULAR_BUILD_CONFIGURATION

# Runtime stage
FROM nginx:alpine

ARG ANGULAR_BUILD_CONFIGURATION=production
ARG DIST_PATH=seatech-frontend
ENV API_URL=http://localhost:9090

COPY --from=builder /app/dist/${DIST_PATH} /usr/share/nginx/html

COPY ./nginx.conf /etc/nginx/conf.d/default.template

RUN for FILE in /usr/share/nginx/html/*; do gzip -k "$FILE"; done

EXPOSE 80

CMD envsubst '\$API_URL' < /etc/nginx/conf.d/default.template > /etc/nginx/conf.d/default.conf && exec nginx -g 'daemon off;'
