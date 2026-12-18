# Builds the app and runs it with the prod profile. Used by Render (or any Docker host).

FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:24-jre
WORKDIR /app
RUN useradd --system --no-create-home app
COPY --from=build /app/target/helpdesk-*.jar app.jar
USER app

ENV SPRING_PROFILES_ACTIVE=prod
# Keep the JVM well inside a 512 MB container, and start faster by using only the quick compiler
ENV JAVA_TOOL_OPTIONS="-XX:TieredStopAtLevel=1 -XX:MaxRAMPercentage=65 -XX:+UseSerialGC -Xss512k -XX:ReservedCodeCacheSize=48m -XX:MaxMetaspaceSize=160m"

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
