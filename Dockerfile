# Stage 1: build the application JAR (tests run with ./mvnw verify, not here)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN mvn -B -q package -Dmaven.test.skip=true

# Stage 2: a smaller image with only Java and the JAR
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/target/library-management-system-*.jar app.jar
# Do not run as root
USER 1000
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
