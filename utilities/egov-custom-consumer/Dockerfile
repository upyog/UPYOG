#FROM eclipse-temurin:17-jre-alpine DO NOT USE: Generic Java 17 Alpine image tag due to security and vulnerability concerns.
FROM amazoncorretto:17.0.21-alpine3.24

# Validate Java4Shell patched runtime
RUN set -e; \
    V=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.version = //p'); \
    echo "Runtime Java version: $V"; \
    case "$V" in \
      17.0.21.[1-9]*|17.0.2[2-9]*|17.0.[3-9][0-9]*) ;; \
      *) echo "ERROR: Java $V is not the required patched version."; exit 1 ;; \
    esac
    
# INSTRUCTIONS ON HOW TO BUILD JAR:
# Move to the location where pom.xml is exist in project and build project using below command
# "mvn clean package"

#RUN cd /opt/mdms && git pull origin master

#RUN cd /opt && wget "https://codeload.github.com/egovernments/egov-mdms-data/zip/master" -O master.zip && unzip master.zip && rm -rf master.zip mdms && mv egov-mdms-data-master mdms 

COPY /target/egov-custom-consumer-1.1.1-SNAPSHOT.jar /opt/egov/egov-custom-consumer.jar

COPY start.sh /usr/bin/start.sh

RUN chmod +x /usr/bin/start.sh

CMD ["/usr/bin/start.sh"]

# NOTE: the two 'RUN' commands can probably be combined inside of a single
# script (i.e. RUN build-and-install-app.sh) so that we can also clean up the
# extra files created during the `mvn package' command. that step inflates the
# resultant image by almost 1.0GB.
