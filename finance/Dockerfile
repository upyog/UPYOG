#FROM egovio/alpine-maven-builder-jdk-8:gcp AS build
#FROM upyogio/alpine-maven-3.9-builder-jdk-8:gcp-v2 AS build
#FROM amazoncorretto:17-alpine AS build
# ==========================================
# Stage 1: Maven Build
# ==========================================
#FROM amazoncorretto:17-alpine AS build DO NOT USE: Generic Java 17 Alpine image tag due to security and vulnerability concerns.
FROM amazoncorretto:17.0.21-alpine3.24 AS build

ARG WORK_DIR
WORKDIR /app

# Install Maven
RUN apk add --no-cache maven

# Copy project files
COPY ${WORK_DIR} ./${WORK_DIR}

# Build application
RUN cd ${WORK_DIR} \
    && mvn clean package -DskipTests


# ==========================================
# Stage 2: Patched Java Runtime
# ==========================================
# Use a specific patched Java 17 version to avoid outdated base-image vulnerabilities.
#FROM eclipse-temurin:17-jdk-jammy AS patched-java
FROM eclipse-temurin:17.0.21.1_2-jdk-jammy AS patched-java


# ==========================================
# Stage 3: WildFly Runtime
# ==========================================

FROM nudmcdg/finance-wildfly40:v5

USER root

# Remove existing Java installation
RUN rm -rf /opt/java/openjdk

# Copy patched Java installation
COPY --from=patched-java /opt/java/openjdk /opt/java/openjdk

# Configure Java environment
ENV JAVA_HOME=/opt/java/openjdk
ENV PATH="${JAVA_HOME}/bin:${PATH}"

# Validate patched runtime Java
RUN set -e; \
    V=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.version = //p'); \
    echo "Runtime Java version: $V"; \
    case "$V" in \
      17.0.21.[1-9]*|17.0.2[2-9]*|17.0.[3-9][0-9]*) ;; \
      *) echo "ERROR: Java $V is not the required patched version."; exit 1 ;; \
    esac; \
    java -version

# Create WildFly log directory
RUN mkdir -p /opt/jboss/wildfly/standalone/log \
    && chown -R jboss:jboss /opt/jboss/wildfly/standalone/log

# Copy application EAR
COPY --from=build /app/egov/egov-ear/target/*.ear /opt/jboss/wildfly/standalone/deployments/

USER jboss

CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0", "-bmanagement", "0.0.0.0", "-Djboss.server.log.dir=/opt/jboss/wildfly/standalone/log", "-Ddb.migration.enabled=false"]
