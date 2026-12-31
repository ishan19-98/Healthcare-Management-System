# syntax=docker/dockerfile:1
# Build the jar inside Docker, so no local Maven build is needed.
FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
# The shared Maven cache is locked, so services compile one at a time to keep RAM use low.
RUN --mount=type=cache,id=healthcare-m2,target=/root/.m2,sharing=locked \
    MAVEN_OPTS="-Xmx512m" mvn -B -q -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre AS jre

# Python base image, because the service runs predict.py for attendance predictions.
FROM python:3.12-slim
ENV JAVA_HOME=/opt/java/openjdk
ENV PATH="${JAVA_HOME}/bin:${PATH}"
WORKDIR /app
# scikit-learn must match the version that created attendance-model.pkl.
RUN pip install --no-cache-dir scikit-learn==1.8.0 "pandas<3"
COPY --from=jre /opt/java/openjdk /opt/java/openjdk
COPY predict.py attendance-model.pkl ./
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8181
ENTRYPOINT ["java", "-jar", "app.jar"]
