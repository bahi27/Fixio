# syntax=docker/dockerfile:1
# Site Coup de Pro : construction Vite, puis nginx sans root (utilisateur 101, port 8080).

FROM node:24-alpine AS construction
WORKDIR /src
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM nginxinc/nginx-unprivileged:1.28-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=construction /src/dist /usr/share/nginx/html
EXPOSE 8080
