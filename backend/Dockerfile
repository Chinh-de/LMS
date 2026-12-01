FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -ntp dependency:go-offline
COPY src src
# Test chạy ở CI; ở đây chỉ đóng gói
RUN ./mvnw -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN useradd --system lms
COPY --from=build /app/target/backend-*.jar app.jar
USER lms
ENTRYPOINT ["java", "-jar", "app.jar"]

# Chỉ worker cần FFmpeg
FROM runtime AS worker
USER root
RUN apt-get update && apt-get install -y --no-install-recommends ffmpeg && rm -rf /var/lib/apt/lists/*
USER lms

# Giữ api là target mặc định
FROM runtime AS api
