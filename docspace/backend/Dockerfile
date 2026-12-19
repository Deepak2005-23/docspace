# Used by Render (Docker runtime) to build and run the Spring Boot backend.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/docspace-backend-1.0.0.jar app.jar
ENV JAVA_OPTS="-Xmx400m"
EXPOSE 8080
# The app reads the PORT environment variable (set by Render).
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
