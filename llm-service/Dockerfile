FROM openjdk:17-jdk-slim

WORKDIR /app

COPY target/llm-service-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]