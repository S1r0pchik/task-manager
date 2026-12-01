FROM maven:3.9-eclipse-temurin-21 AS test
WORKDIR /app
COPY pom.xml .
COPY src src
COPY resources resources
COPY test test
ARG CI_RUN=local
RUN --mount=type=cache,target=/root/.m2 echo "CI run: $CI_RUN" && mvn -B test

FROM test AS build
RUN --mount=type=cache,target=/root/.m2 mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
COPY --from=build /app/target/task-manager-1.0.0.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
