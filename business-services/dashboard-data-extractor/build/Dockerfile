#FROM egovio/alpine-maven-builder-jdk-8:1-master-NA-6036091e AS build
#FROM amazoncorretto:17-alpine AS build  DO NOT USE: Generic Java 17 Alpine image tag due to security and vulnerability concerns.
# Use a specific, version-pinned Amazon Corretto 17 base image.
FROM amazoncorretto:17.0.21-alpine3.24 AS build

ARG WORK_DIR
WORKDIR /app

# Install Maven
RUN apk add --no-cache maven

# copy the project files
COPY ${WORK_DIR}/pom.xml ./pom.xml

COPY ${WORK_DIR}/build/start.sh ./start.sh

# not useful for stateless builds
# RUN mvn -B dependency:go-offline

COPY ${WORK_DIR}/src ./src
RUN mvn -B -f /app/pom.xml package


# Create runtime image
#FROM egovio/8-openjdk-alpine
#FROM egovio/amazoncorretto:17-alpine3.19
#FROM egovio/amazoncorretto:17-alpine
#FROM amazoncorretto:17-alpine
FROM amazoncorretto:17.0.21-alpine3.24
RUN apk add --no-cache fontconfig ttf-dejavu

# Java4Shell CVE-2026-114938 guard
RUN set -e; \
    V=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.version = //p'); \
    echo "Runtime Java version: $V"; \
    case "$V" in \
      17.0.21.[1-9]*|17.0.2[2-9]*|17.0.[3-9][0-9]*) ;; \
      *) echo "ERROR: Java $V is affected by CVE-2026-114938. Use a patched base image."; exit 1 ;; \
    esac
	
WORKDIR /opt/egov

COPY --from=build /app/target/*.jar /app/start.sh /opt/egov/

RUN chmod +x /opt/egov/start.sh

CMD ["/opt/egov/start.sh"]
