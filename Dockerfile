# Image du serveur web de Ladybug (étape W8d) : construit tout depuis les sources,
# page web comprise (Node est téléchargé par Maven), puis ne garde que le jar.
# Aucun secret ici : le code d'accès arrive par LADYBUG_ACCESS_CODE à l'exécution.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
# le Node que Maven télécharge a besoin de libatomic, absente de cette image
RUN apt-get update && apt-get install -y --no-install-recommends libatomic1 \
    && rm -rf /var/lib/apt/lists/*
COPY . .
# les tests tournent sur GitHub ; ne jamais ajouter -Dskip.npm : sans la page web, le serveur répond 404
RUN mvn -B -q -pl modules/ladybug-server -am -DskipTests package \
    && cp modules/ladybug-server/target/ladybug-server-*.jar /ladybug-server.jar

FROM eclipse-temurin:21-jre
RUN useradd --system --create-home ladybug
USER ladybug
COPY --from=build /ladybug-server.jar /app/ladybug-server.jar
# derrière le proxy HTTPS de l'hébergeur : lire ses en-têtes (adresse et protocole publics),
# sinon le contrôle d'origine du WebSocket refuse les navigateurs ;
# le serveur en ligne refuse de démarrer sans code d'accès
ENV SERVER_FORWARD_HEADERS_STRATEGY=framework \
    LADYBUG_ACCESS_REQUIRED=true \
    JAVA_OPTS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC"
EXPOSE 8080
# PORT est donné par l'hébergeur (Render) ; 8080 sinon
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/ladybug-server.jar --server.address=0.0.0.0 --server.port=${PORT:-8080}"]
