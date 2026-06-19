FROM eclipse-temurin:21-jdk-jammy AS builder
WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw
RUN ./mvnw -q -DskipTests dependency:go-offline

COPY src/ src/
RUN ./mvnw -q -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN groupadd --system documind && useradd --system --gid documind --create-home --home-dir /app documind

COPY --from=builder /workspace/target/documindai-0.0.1-SNAPSHOT.jar /app/app.jar
RUN mkdir -p /app/data/uploads && chown -R documind:documind /app

ENV SPRING_PROFILES_ACTIVE=prod \
    DOCUMIND_DB_URL=jdbc:postgresql://db:5432/documind \
    DOCUMIND_DB_USERNAME=documind \
    DOCUMIND_DB_PASSWORD=documind \
    DOCUMIND_LLM_PROVIDER=google-gemini \
    DOCUMIND_STORAGE_UPLOAD_DIR=/app/data/uploads

USER documind
EXPOSE 8080
VOLUME ["/app/data/uploads"]
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]

