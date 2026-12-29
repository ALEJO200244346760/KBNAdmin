# Backend (kbn-backend) para Railway.
# Railway cobra la RAM por minuto: sin límites la JVM reserva ~600 MB aunque la app casi no los use.

FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY kbn-backend/.mvn .mvn
COPY kbn-backend/mvnw kbn-backend/pom.xml ./
RUN chmod +x mvnw && ./mvnw -q dependency:go-offline
COPY kbn-backend/src src
RUN ./mvnw -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# Heap fijo y chico, GC serial (el que menos memoria usa) y menos memoria fuera del heap.
ENV JAVA_OPTS="-Xms256m -Xmx256m -XX:+UseSerialGC -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=48m -XX:TieredStopAtLevel=1 -Xss512k -XX:MaxDirectMemorySize=32m -XX:+ExitOnOutOfMemoryError"

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
