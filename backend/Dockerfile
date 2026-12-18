# ---- build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# ---- run ----
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 gemstock && mkdir -p /app/data && chown gemstock /app/data
COPY --from=build /src/target/gemstock-api.jar app.jar
USER gemstock
EXPOSE 8080
ENV STORAGE_DIR=/app/data/uploads
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
