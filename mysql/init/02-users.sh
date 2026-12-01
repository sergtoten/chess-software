#!/bin/bash
# Se ejecuta una sola vez, cuando el volumen de MySQL está vacío, después de 01-schema.sql.
# Crea un usuario de MySQL por servicio con los permisos mínimos que necesita.
# Es un .sh y no un .sql porque tiene que leer las contraseñas de las variables de entorno.
set -e

mysql --user=root --password="$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" <<SQL
CREATE USER 'register'@'%' IDENTIFIED BY '${REGISTER_DB_PASSWORD}';
GRANT INSERT ON ${MYSQL_DATABASE}.users       TO 'register'@'%';
GRANT INSERT ON ${MYSQL_DATABASE}.credentials TO 'register'@'%';

CREATE USER 'login'@'%' IDENTIFIED BY '${LOGIN_DB_PASSWORD}';
GRANT SELECT ON ${MYSQL_DATABASE}.users       TO 'login'@'%';
GRANT SELECT ON ${MYSQL_DATABASE}.credentials TO 'login'@'%';
GRANT SELECT, INSERT, DELETE ON ${MYSQL_DATABASE}.sessions TO 'login'@'%';
SQL
