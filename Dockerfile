# Build stage: compile the web version with Maven
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY web/pom.xml .
COPY web/src ./src
RUN mvn -q -DskipTests package

# Run stage: small image with only Java and the built files
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/cinebook-web.jar app.jar
COPY --from=build /build/target/lib ./lib
EXPOSE 10000
CMD ["java", "-cp", "app.jar:lib/*", "WebApp"]
