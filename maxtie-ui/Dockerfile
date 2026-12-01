# ---- Frontend (Angular, served by nginx) ----
FROM node:24-alpine AS build
WORKDIR /ui

# Install dependencies first so they're cached unless the lockfile changes.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npx ng build --configuration production

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /ui/dist/maxtie-ui/browser /usr/share/nginx/html
EXPOSE 80
