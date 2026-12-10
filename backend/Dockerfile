FROM maven:3.10.2-eclipse-temurin-25-noble AS build
WORKDIR /workspace
COPY pom.xml ./pom.xml
RUN mvn -B -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -B -q package

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN mkdir -p /app/uploads && chown -R 10001:0 /app
COPY --from=build --chown=10001:0 /workspace/target/shop-api-1.0.0.jar /app/app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","/app/app.jar"]
