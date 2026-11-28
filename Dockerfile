
# Stage 1: Build
FROM maven:3.9.6-eclipse-temurin-21 AS builder

WORKDIR /build

# Copy Maven project
COPY pom.xml .

# Copy source code
COPY src ./src

# Build application
RUN mvn -B -ntp clean package -DskipTests

# Stage 2: Runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copy executable Spring Boot JAR
COPY --from=builder /build/target/devops-ecommerce-1.0.0-exec.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
