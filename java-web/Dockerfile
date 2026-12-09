FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B clean package

FROM tomcat:10.1-jdk17-temurin
RUN rm -rf "${CATALINA_HOME}/webapps/"* && mkdir -p "${CATALINA_HOME}/webapps/ROOT"
COPY --from=build /app/target/football.war /usr/local/tomcat/webapps/football.war
COPY deploy/root-index.html /usr/local/tomcat/webapps/ROOT/index.html
COPY deploy/render-start.sh /usr/local/bin/goalazo-start
RUN sed -i 's/\r$//' /usr/local/bin/goalazo-start && chmod 755 /usr/local/bin/goalazo-start
ENV PORT=8080
ENV CATALINA_OPTS="-Xms48m -Xmx256m -XX:+UseSerialGC"
EXPOSE 8080
CMD ["/usr/local/bin/goalazo-start"]
