FROM openjdk:17-jdk-slim

WORKDIR /app

COPY target/otel-storage-*.jar app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]