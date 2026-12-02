FROM maven:3.9.13-eclipse-temurin-25 AS compilacion
WORKDIR /proyecto
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src src
RUN mvn -B package -DskipTests

COPY docker/ContainerProbe.java /tmp/ContainerProbe.java
RUN mkdir -p /opt/probe/classes /opt/probe/lib /tmp/probe-jar \
    && javac --release 17 -d /opt/probe/classes /tmp/ContainerProbe.java \
    && cd /tmp/probe-jar \
    && jar xf /proyecto/target/gestion-beneficiarios-1.0.0.jar BOOT-INF/lib \
    && cp BOOT-INF/lib/postgresql-*.jar /opt/probe/lib/

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN groupadd --system aplicacion && useradd --system --gid aplicacion aplicacion
COPY --from=compilacion /proyecto/target/gestion-beneficiarios-1.0.0.jar /app/app.jar
COPY --from=compilacion /opt/probe /app/probe
COPY docker-entrypoint.sh /app/docker-entrypoint.sh
RUN sed -i 's/\r$//' /app/docker-entrypoint.sh \
    && chmod +x /app/docker-entrypoint.sh \
    && chown -R aplicacion:aplicacion /app
USER aplicacion
EXPOSE 8080
ENTRYPOINT ["/app/docker-entrypoint.sh"]
