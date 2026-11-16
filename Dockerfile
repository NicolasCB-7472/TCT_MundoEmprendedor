FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B package

FROM tomcat:11.0-jre25-temurin
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /build/target/mundoemprendedor.war /usr/local/tomcat/webapps/ROOT.war
EXPOSE 8080
