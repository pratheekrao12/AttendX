FROM eclipse-temurin:21-jdk-jammy as build
WORKDIR /workspace

# Use Maven to build (assumes maven wrapper or mvn available in CI)
COPY pom.xml mvnw* ./
COPY src ./src
RUN ./mvnw -B -DskipTests package || mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=build /workspace/target/attendx-0.1.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
