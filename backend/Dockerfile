# Build from the repository root: docker build -f backend/Dockerfile .
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /src
COPY backend/.mvn .mvn
COPY backend/mvnw backend/pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY backend/src src
RUN ./mvnw -q -B -DskipTests package

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN adduser -S -D -H pagtuon
COPY --from=build /src/target/pagtuon.jar app.jar
COPY content content
USER pagtuon
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
