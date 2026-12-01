FROM eclipse-temurin:21.0.13.1_2-jdk-noble AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw
COPY src src
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21.0.13.1_2-jre-noble
WORKDIR /app
COPY --from=build /src/target/*.jar /app/bicho.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "/app/bicho.jar"]
