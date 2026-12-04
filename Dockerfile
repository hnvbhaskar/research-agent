# ---- build stage ----
FROM maven:3.9-amazoncorretto-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# ---- run stage ----
FROM amazoncorretto:21-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENV PORT=7860
EXPOSE 7860
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","app.jar"]