# API image (F-10 decision 7d). Build from the api/ folder: docker build -t lumavo-api api
#
# Stage 1 compiles the jar with the Maven wrapper, so the build is the same on any machine with Docker.
# Tests are not run here: CI runs them on every pull request before anything reaches main.
FROM eclipse-temurin:26.0.2.1_1-jdk-noble AS build
WORKDIR /build

# Dependencies first: this layer is reused as long as pom.xml and the wrapper don't change.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -q dependency:go-offline

COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -q package -DskipTests \
    && cp target/signage-api-*.jar application.jar

# Split the jar into layers (libraries, loader, snapshot libraries, our code), each in its own folder.
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted


# Stage 2: runtime only. JRE, no build tools, no sources, not root.
FROM eclipse-temurin:26.0.2.1_1-jre-noble
LABEL org.opencontainers.image.source="https://github.com/tek0t0/lumavo" \
      org.opencontainers.image.description="Lumavo API (Spring Boot)"

RUN groupadd --system --gid 10001 app \
    && useradd --system --uid 10001 --gid app --no-create-home app
WORKDIR /app

# Least-changing layer first, our own code last: a code-only release changes only the last layer.
COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./

USER app
EXPOSE 8080

# Heap sized from the container's memory limit (compose), not the host's RAM.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75" \
    SPRING_PROFILES_ACTIVE=prod

# Readiness without curl (not in the JRE image): bash's /dev/tcp sends a plain HTTP request.
HEALTHCHECK --interval=10s --timeout=5s --start-period=60s --retries=6 \
    CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080 && printf "GET /actuator/health/readiness HTTP/1.0\r\n\r\n" >&3 && grep -q "\"UP\"" <&3'

ENTRYPOINT ["java", "-jar", "application.jar"]
