# syntax=docker/dockerfile:1
# Build the jar inside Docker, so no local Maven build is needed.
FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
# The shared Maven cache is locked, so services compile one at a time to keep RAM use low.
RUN --mount=type=cache,id=healthcare-m2,target=/root/.m2,sharing=locked \
    MAVEN_OPTS="-Xmx512m" mvn -B -q -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8761
ENTRYPOINT ["java", "-jar", "app.jar"]
