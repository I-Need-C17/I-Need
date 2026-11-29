FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src src
RUN ./mvnw -B package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S ineed && adduser -S ineed -G ineed
COPY --from=builder /app/target/ineed-backend.jar /app/ineed-backend.jar
RUN chown -R ineed:ineed /app

USER ineed
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/ineed-backend.jar"]
