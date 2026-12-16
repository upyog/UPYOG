#!/bin/sh
set -e
baseurl=$DB_URL
echo "the baseurl : $DB_URL"
schemasetter="?currentSchema="
schemas=$SCHEMA_NAME
echo "the schemas : $schemas"
OLD_IFS="$IFS"
IFS=','
for schemaname in $schemas
do
    echo "the schema name : ${baseurl}${schemasetter}${schemaname}"
    flyway -url="${baseurl}${schemasetter}${schemaname}" -table="$SCHEMA_TABLE" -user="$FLYWAY_USER" -password="$FLYWAY_PASSWORD" -locations="$FLYWAY_LOCATIONS" -baselineOnMigrate=true -outOfOrder=true -ignoreMigrationPatterns="*:missing" migrate
done
IFS="$OLD_IFS"