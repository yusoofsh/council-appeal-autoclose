# syntax=docker/dockerfile:1

# ---- Stage 1: build the React staff UI ----
FROM node:20-alpine AS frontend
WORKDIR /build
COPY appeal-frontend/package.json appeal-frontend/package-lock.json ./
RUN npm ci
COPY appeal-frontend/ ./
RUN npm run build

# ---- Stage 2: build the Spring Boot backend (with the UI as static assets) ----
FROM maven:3.10.0-eclipse-temurin-27 AS backend
WORKDIR /build
COPY appeal-backend/pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY appeal-backend/src ./src
# Serve the built staff UI from the same container as the API.
# Spring Boot serves classpath:/static/index.html at "/"; /appeals stays with the controller.
COPY --from=frontend /build/dist ./src/main/resources/static
RUN mvn -B -q -DskipTests package

# ---- Stage 3: runtime ----
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=backend /build/target/appeal-backend-1.0.0.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
