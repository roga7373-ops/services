FROM node:24-alpine AS build

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .

ARG VITE_TOKEN_CLIENT_ID=service-a
ARG VITE_TOKEN_SECRET=service-a-secret
RUN npm run build

FROM nginx:alpine

ENV PERSON_API_UPSTREAM=http://host.docker.internal:8092 \
    AUTH_API_UPSTREAM=http://host.docker.internal:8093

COPY --from=build /app/dist /usr/share/nginx/html
RUN rm -f /etc/nginx/conf.d/default.conf
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/healthz > /dev/null || exit 1
