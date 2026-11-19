FROM eclipse-temurin:17-jre

WORKDIR /app

COPY target/*.war app.war

EXPOSE 10000

ENTRYPOINT ["java", "-Xms128m", "-Xmx384m", "-Dserver.port=10000", "-jar", "app.war"]
