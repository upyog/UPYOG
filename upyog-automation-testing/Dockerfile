#FROM amazoncorretto:17 DO NOT USE: Generic Java 17 Alpine image tag due to security and vulnerability concerns.
FROM amazoncorretto:17.0.21-alpine3.24

# Validate patched Java runtime
RUN set -e; \
    V=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.version = //p'); \
    echo "Runtime Java version: $V"; \
    case "$V" in \
      17.0.21.[1-9]*|17.0.2[2-9]*|17.0.[3-9][0-9]*) ;; \
      *) echo "ERROR: Java $V is not the required patched version."; exit 1 ;; \
    esac
    
WORKDIR /app

COPY target/*.jar app.jar

EXPOSE 9591

ENTRYPOINT ["java", "-jar", "app.jar"]