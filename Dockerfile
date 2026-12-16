FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY backend/pom.xml .
COPY backend/src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre AS runtime
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
ENTRYPOINT ["java", "-jar", "app.jar"]
USER 10001
EXPOSE 8080

FROM runtime AS ci-artifact
COPY backend/target/backend-0.0.1-SNAPSHOT.jar app.jar

FROM runtime AS local-build
COPY --from=build /src/target/backend-0.0.1-SNAPSHOT.jar app.jar
