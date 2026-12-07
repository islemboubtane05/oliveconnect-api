
# Étape 1 : construction de l'application Angular
FROM node:22-alpine AS build

WORKDIR /app

# Installer les dépendances à partir du fichier de verrouillage
COPY package*.json ./
RUN npm ci

# Copier les fichiers sources Angular
COPY . .

# Générer la version de production
RUN npm run build

# Étape 2 : servir Angular avec Nginx
FROM nginx:alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf

# Copier les fichiers Angular compilés
COPY --from=build /app/dist/oliveconnect-frontend/browser/ /usr/share/nginx/html/

EXPOSE 80
