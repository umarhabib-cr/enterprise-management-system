FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
# Retry transient Maven Central throttling instead of failing the image build on HTTP 429.
RUN for attempt in 1 2 3 4; do \
      mvn -U -B clean package -DskipTests && exit 0; \
      echo "Maven build attempt ${attempt} failed; retrying after backoff."; \
      sleep $((attempt * 15)); \
    done; exit 1
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 appuser
COPY --from=build /workspace/target/enterprise-management-system-0.1.0-SNAPSHOT.jar app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75.0","-jar","/app/app.jar"]
