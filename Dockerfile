FROM eclipse-temurin:21-jdk AS build
WORKDIR /src

COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src

RUN chmod +x mvnw && ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /src/target/app.war /app/app.war

EXPOSE 10000

ENTRYPOINT ["java", "-Xms128m", "-Xmx384m", "-jar", "/app/app.war"]
