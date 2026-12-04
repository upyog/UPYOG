#FROM egovio/alpine-maven-builder-jdk-8:gcp AS build
#FROM upyogio/alpine-maven-3.9-builder-jdk-8:gcp-v2 AS build
#FROM amazoncorretto:17-alpine AS build
FROM amazoncorretto:17.0.21-alpine3.24 AS build

ARG WORK_DIR
WORKDIR /app

# Install Maven
RUN apk add --no-cache maven

# copy the project files
COPY ${WORK_DIR} ./${WORK_DIR}
RUN cd ${WORK_DIR} \
     && mvn clean package -DskipTests

#COPY entrypoint.sh ./${WORK_DIR}/entrypoint.sh
#RUN chmod +x ./${WORK_DIR}/entrypoint.sh && ./${WORK_DIR}/entrypoint.sh

# Create runtime image
#FROM egovio/wildfly:1-helm-fin-e6312078
#FROM egovio/wildfly:wildfly-docker-9371e7becf-5
FROM nudmcdg/finance-wildfly40:v5

USER root

# Validate Java4Shell patched runtime
RUN set -e; \
    V=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.version = //p'); \
    echo "Runtime Java version: $V"; \
    case "$V" in \
      17.0.21.[1-9]*|17.0.2[2-9]*|17.0.[3-9][0-9]*) ;; \
      *) echo "ERROR: Java $V is not the required patched version."; exit 1 ;; \
    esac

RUN mkdir -p /opt/jboss/wildfly/standalone/log && chown -R jboss:jboss /opt/jboss/wildfly/standalone/log
COPY --from=build /app/egov/egov-ear/target/*.ear /opt/jboss/wildfly/standalone/deployments/
USER jboss

CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0", "-bmanagement", "0.0.0.0", "-Djboss.server.log.dir=/opt/jboss/wildfly/standalone/log", "-Ddb.migration.enabled=true"]
