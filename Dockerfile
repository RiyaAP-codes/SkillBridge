
# Build the Kotlin + Spring Boot application
FROM maven:3.9-eclipse-temurin-22 AS build

WORKDIR /app
COPY . .

# Use the safe environment-based configuration in the image
RUN cp src/main/kotlin/resources/application-example.properties \
       src/main/kotlin/resources/application.properties \
    && chmod +x mvnw \
    && ./mvnw -B clean package -DskipTests

# Run the packaged application
FROM eclipse-temurin:22-jre

WORKDIR /app
COPY --from=build /app/target/demo-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8081

CMD ["java", "-jar", "app.jar"]
