# ---- Backend (Spring Boot) ----
# Build stage: official Maven image, so the (gitignored) maven-wrapper.jar isn't needed.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Resolve dependencies first so they're cached unless pom.xml changes.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests package

# Runtime stage
FROM eclipse-temurin:21-jre
WORKDIR /app

# Non-root user; uploads live in /data/uploads (mounted as a volume in compose).
RUN useradd --system --uid 10001 maxtie \
    && mkdir -p /data/uploads \
    && chown -R maxtie /data
USER maxtie

COPY --from=build /build/target/*.jar app.jar

ENV APP_UPLOAD_DIR=/data/uploads
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
