FROM openjdk:17-jdk-slim

WORKDIR /app

COPY target/otel-collector-*.jar app.jar

EXPOSE 8081 4317 4318

ENTRYPOINT ["java", "-jar", "app.jar"]