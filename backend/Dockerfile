FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN chmod +x mvnw && ./mvnw -B -DskipTests package && cp target/backend-0.0.1-SNAPSHOT.jar /app/app.jar
FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* && groupadd --system reviewtrace && useradd --system --gid reviewtrace reviewtrace
WORKDIR /app
COPY --from=build /app/app.jar app.jar
USER reviewtrace
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
