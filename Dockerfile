# Builds the whole app as one image: Spring Boot also serves the React app, so there is only one address.
# Try it with: docker build -t pulsart .

FROM node:22-alpine AS frontend
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk AS backend
WORKDIR /backend
COPY backend/ ./
COPY --from=frontend /frontend/dist/ src/main/resources/static/
# CI runs the tests before anything is merged
RUN ./mvnw -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre
RUN useradd --system pulsart
USER pulsart
COPY --from=backend /backend/target/pulsart-backend-*.jar /app.jar
EXPOSE 8080
# For a small server with 512 MB: leave room next to the heap, and start faster with the quick compiler only
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=50", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-jar", "/app.jar"]
