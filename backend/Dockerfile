# Build stage: compile and package the application without running tests (CI runs them).
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src/ src/
RUN ./mvnw -B -q package -DskipTests -Dspotless.check.skip=true

# Runtime stage: a small JRE image running as a non-root user.
FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 1001 undoomscroll
COPY --from=build /app/target/*.jar app.jar
USER undoomscroll
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
