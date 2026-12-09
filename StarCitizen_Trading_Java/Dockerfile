# Build stage — produces the fat jar. Dependencies resolve in their own layer
# so a source-only change doesn't re-download the world.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Runtime stage — JRE only, no Maven, no sources. Alpine keeps this at
# ~378MB vs ~540MB on the glibc JRE; the app is pure Java with no native
# dependencies, so musl makes no difference to it.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Written by the deploy script from the git SHA; shown on /about. Falls back
# to the Maven version when absent.
ARG VERSION=""
RUN if [ -n "$VERSION" ]; then printf '%s' "$VERSION" > /app/VERSION; fi

COPY --from=build /build/target/*.jar /app/app.jar

# Unprivileged: the app only needs to read its own jar and reach the network.
RUN addgroup -S sctrading \
    && adduser -S -u 10001 -G sctrading sctrading \
    && chown -R sctrading:sctrading /app
USER sctrading

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
