#dependency
FROM maven:3-eclipse-temurin-21 AS dependency

WORKDIR /app

COPY pom.xml .

RUN mvn dependency:go-offline -B

#build
FROM dependency AS builder

COPY src ./src

RUN mvn clean package -DskipTests

#run
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar

ENTRYPOINT ["java","-jar","app.jar"]
