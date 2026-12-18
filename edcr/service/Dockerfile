# EDCR Service Docker image
# Build stage: compiles the EAR with JDK 17
# Runtime stage: deploys to WildFly 26
#FROM egovio/alpine-maven-builder-jdk-8:gcp AS build
#FROM amazoncorretto:17-alpine AS build
# ==========================================
# Stage 1: Maven Build
# ==========================================
#FROM amazoncorretto:17-alpine AS build DO NOT USE: Generic Java 17 Alpine image tag due to security and vulnerability concerns.
# Use a specific, version-pinned Amazon Corretto 17 base image.
FROM amazoncorretto:17.0.21-alpine3.24 AS build

ARG WORK_DIR
WORKDIR /app

# Install Maven
RUN apk add --no-cache maven

# Copy project files
COPY ${WORK_DIR} ./${WORK_DIR}

# Build application
RUN cd ${WORK_DIR} && \
    mvn clean package -DskipTests


# ==========================================
# Stage 2: Patched Java Runtime
# ==========================================

FROM eclipse-temurin:17-jdk-jammy AS patched-java


# ==========================================
# Stage 3: eDCR WildFly Runtime
# ==========================================

FROM nudmcdg/edcr-wildfly:40-v1

USER root

# Remove existing Java installation
RUN rm -rf /opt/java/openjdk

# Copy patched Java installation
COPY --from=patched-java /opt/java/openjdk /opt/java/openjdk

# Configure Java environment
ENV JAVA_HOME=/opt/java/openjdk
ENV PATH="${JAVA_HOME}/bin:${PATH}"

# Validate patched Java runtime
RUN set -e; \
    V=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.version = //p'); \
    echo "Runtime Java version: $V"; \
    case "$V" in \
      17.0.21.[1-9]*|17.0.2[2-9]*|17.0.[3-9][0-9]*) ;; \
      *) echo "ERROR: Java $V is not the required patched version."; exit 1 ;; \
    esac; \
    java -version

# Copy application EAR
COPY --from=build /app/egov/egov-ear/target/*.ear /opt/jboss/wildfly/standalone/deployments/

USER jboss

CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0", "-bmanagement", "0.0.0.0", "-Ddb.migration.enabled=false"]
