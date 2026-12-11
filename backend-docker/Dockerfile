# Etapa 1: Compilacion Maven con JDK 17
FROM maven:3.9.9-eclipse-temurin-17-alpine AS compilador
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

# Etapa 2: Imagen ligera de ejecucion JRE 17
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=compilador /build/target/security-muni-docker-api-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
