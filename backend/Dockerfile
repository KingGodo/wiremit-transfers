FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -DskipTests dependency:go-offline
COPY src src
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S wiremit && adduser -S wiremit -G wiremit
COPY --from=build /src/target/transfers-0.0.1-SNAPSHOT.jar app.jar
USER wiremit
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
