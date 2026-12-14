# Stage 1: Build .jar
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B || true
COPY src ./src
RUN mvn package -DskipTests -B

# Stage 2: Run .jar
FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache tzdata fontconfig ttf-dejavu
ENV TZ=Asia/Ho_Chi_Minh

WORKDIR /app
COPY --from=build /app/target/billing-hub-*.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
