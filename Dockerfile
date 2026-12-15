# syntax=docker/dockerfile:1
# Serveur Coup de Pro : construction Maven, puis image distroless sans shell, utilisateur non root.

FROM maven:3.9-eclipse-temurin-21 AS construction
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -q -B -DskipTests -pl app -am package \
    && cp app/target/app-*.jar /bahi27.jar \
    && mkdir -p /donnees/pieces-jointes

FROM gcr.io/distroless/java21-debian12:nonroot
WORKDIR /app
COPY --from=construction /bahi27.jar /app/bahi27.jar
# Dossier des fichiers envoyes : un volume monte ici herite de ce proprietaire non root.
COPY --from=construction --chown=nonroot:nonroot /donnees /var/lib/bahi27
USER nonroot
ENV BAHI27_STOCKAGE_DOSSIER=/var/lib/bahi27/pieces-jointes
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/bahi27.jar"]
