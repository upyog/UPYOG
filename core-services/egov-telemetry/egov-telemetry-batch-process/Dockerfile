# Runtime JRE 17 (aligned with pom.xml / Maven Enforcer Java 17).
#FROM eclipse-temurin:17-jre-alpine
FROM amazoncorretto:17.0.21-alpine3.24
# Runtime JRE 17 (aligned with pom.xml / Maven Enforcer Java 17).
#FROM eclipse-temurin:17-jre-alpine AS build DO NOT USE: Generic Java 17 Alpine image tag due to security and vulnerability concerns.
# Use a specific, version-pinned Amazon Corretto 17 base image.
FROM amazoncorretto:17.0.21-alpine3.24 
MAINTAINER Sivaprakash Ramasamy<sivaprakash.ramasamy@tarento.com>
 # INSTRUCTIONS ON HOW TO BUILD JAR:
# Move to the location where pom.xml is exist in project and build project using below command
# "mvn clean package"
COPY target/egov-telemetry-batch-process-0.0.1-SNAPSHOT-jar-with-dependencies.jar /opt/egov/egov-telemetry-batch-process.jar
COPY datefile /opt/datefile
COPY start.sh /usr/bin/start.sh
RUN chmod +x /usr/bin/start.sh
CMD ["/usr/bin/start.sh"]

MAINTAINER Sivaprakash Ramasamy<sivaprakash.ramasamy@tarento.com>
 # INSTRUCTIONS ON HOW TO BUILD JAR:
# Move to the location where pom.xml is exist in project and build project using below command
# "mvn clean package"
COPY target/egov-telemetry-batch-process-0.0.1-SNAPSHOT-jar-with-dependencies.jar /opt/egov/egov-telemetry-batch-process.jar
COPY datefile /opt/datefile
COPY start.sh /usr/bin/start.sh
RUN chmod +x /usr/bin/start.sh
CMD ["/usr/bin/start.sh"]
