# syntax=docker/dockerfile:1
# Serveur Fixio : construction Maven, puis image distroless sans shell, utilisateur non root.

FROM maven:3.9-eclipse-temurin-21 AS construction
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -q -B -DskipTests -pl app -am package \
    && cp app/target/app-*.jar /fixio.jar \
    && mkdir -p /donnees/pieces-jointes

FROM gcr.io/distroless/java21-debian12:nonroot
WORKDIR /app
COPY --from=construction /fixio.jar /app/fixio.jar
# Dossier des fichiers envoyes : un volume monte ici herite de ce proprietaire non root.
COPY --from=construction --chown=nonroot:nonroot /donnees /var/lib/fixio
USER nonroot
ENV BAHI27_STOCKAGE_DOSSIER=/var/lib/fixio/pieces-jointes
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/fixio.jar"]
