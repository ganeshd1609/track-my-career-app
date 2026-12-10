
# Stage 1: Build
FROM eclipse-temurin:21-jdk AS build

WORKDIR /build

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/

RUN sh ./mvnw --batch-mode --no-transfer-progress -DskipTests package

# Stage 2: Run
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /build/target/*.jar app.jar

USER 10001:10001

ENV PORT=10000

EXPOSE 10000

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
