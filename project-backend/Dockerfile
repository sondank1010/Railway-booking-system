FROM eclipse-temurin:21-jdk-alpine
LABEL authors="Hoang Son"
COPY target/project-backend-0.0.1-SNAPSHOT.jar app.jar
WORKDIR /app
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app.jar"]
