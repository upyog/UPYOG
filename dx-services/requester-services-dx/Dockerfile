# Build Stage
#FROM amazoncorretto:17-alpine AS build DO NOT USE: Generic Java 17 Alpine image tag due to security and vulnerability concerns.
# Use a specific, version-pinned Amazon Corretto 17 base image.
FROM amazoncorretto:17.0.21-alpine3.24

ARG WORK_DIR
WORKDIR /app

RUN apk add --no-cache maven

# Copy pom first for layer caching
COPY ${WORK_DIR}/pom.xml ./pom.xml

# Copy source code
COPY ${WORK_DIR}/src ./src

# Build application
RUN mvn -B clean package

# Runtime Stage
#FROM amazoncorretto:17-alpine
FROM amazoncorretto:17.0.21-alpine3.24

# Java4Shell CVE-2026-114938 guard
RUN set -e; \
    V=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.version = //p'); \
    echo "Runtime Java version: $V"; \
    case "$V" in \
      17.0.21.[1-9]*|17.0.2[2-9]*|17.0.[3-9][0-9]*) ;; \
      *) echo "ERROR: Java $V is affected by CVE-2026-114938. Use a patched base image."; exit 1 ;; \
    esac

WORKDIR /opt/egov

# Copy generated JAR
COPY --from=build /app/target/*.jar /opt/egov/requester-services-dx.jar

# Copy required files
COPY Test-Class3DocumentSigner2014.pfx /tmp/esign-configs/
COPY PRENIOUA.lic /tmp/esign-configs/
COPY start.sh /usr/bin/start.sh

# Create required directories
RUN mkdir -p /tmp/esign-tmp \
    && chmod 777 /tmp/esign-tmp \
    && mkdir -p /tmp/esign-output \
    && chmod 777 /tmp/esign-output \
    && chmod +x /usr/bin/start.sh

CMD ["/usr/bin/start.sh"]
