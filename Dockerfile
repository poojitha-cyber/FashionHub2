
# ==============================================================================
# Multi-Stage Dockerfile for FashionHub - Java 21 Spring Boot
# ==============================================================================

# Stage 1: Maven Build
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder

WORKDIR /build

# Copy Maven configuration and project dependencies
COPY pom.xml .
COPY settings.xml .

# Download dependencies using the configured Maven mirror
RUN mvn -s settings.xml dependency:go-offline -B

# Copy application source
COPY src ./src

# Build Spring Boot executable JAR
RUN mvn -s settings.xml clean package -DskipTests -B

# Stage 2: Production Runtime
FROM eclipse-temurin:21-jre-alpine

LABEL maintainer="DevOps Team"
LABEL description="FashionHub E-Commerce Application"
LABEL version="1.0.0"

# Create non-root application user
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copy generated JAR
COPY --from=builder /build/target/devops-ecommerce-1.0.0.jar app.jar

# Set permissions
RUN chown -R appuser:appgroup /app

USER appuser

# Spring Boot port
EXPOSE 8080

# Start application
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
