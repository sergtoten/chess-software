#!/bin/bash
set -e

mysql --user=root --password="$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" <<SQL
CREATE USER 'register'@'%' IDENTIFIED BY '${REGISTER_DB_PASSWORD}';
GRANT INSERT ON ${MYSQL_DATABASE}.users       TO 'register'@'%';
GRANT INSERT ON ${MYSQL_DATABASE}.credentials TO 'register'@'%';

CREATE USER 'login'@'%' IDENTIFIED BY '${LOGIN_DB_PASSWORD}';
GRANT SELECT ON ${MYSQL_DATABASE}.users       TO 'login'@'%';
GRANT SELECT ON ${MYSQL_DATABASE}.credentials TO 'login'@'%';
GRANT SELECT, INSERT, DELETE ON ${MYSQL_DATABASE}.sessions TO 'login'@'%';

CREATE USER 'analytics'@'%' IDENTIFIED BY '${ANALYTICS_DB_PASSWORD}';
GRANT SELECT, INSERT, UPDATE, DELETE ON analytics.* TO 'analytics'@'%';
GRANT SELECT (id, username) ON ${MYSQL_DATABASE}.users TO 'analytics'@'%';
SQL
