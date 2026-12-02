# Stage 1: build
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# Stage 2: run (small image, non-root user)
FROM eclipse-temurin:17-jre
RUN useradd -r -u 1001 fixloop && mkdir -p /data/uploads && chown -R fixloop /data
WORKDIR /app
COPY --from=build /app/target/fixloop-1.0.0.jar app.jar
USER fixloop
ENV SPRING_PROFILES_ACTIVE=prod UPLOAD_DIR=/data/uploads
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","app.jar"]
