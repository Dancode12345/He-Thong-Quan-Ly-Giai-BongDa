#!/bin/sh
set -eu
port=${PORT:-8080}
case "$port" in
  ''|*[!0-9]*) echo "PORT must be numeric" >&2; exit 1 ;;
esac
if [ "$port" -lt 1 ] || [ "$port" -gt 65535 ]; then
  echo "PORT must be between 1 and 65535" >&2
  exit 1
fi
config="$CATALINA_HOME/conf/server.xml"
# The stock Tomcat HTTP connector listens on all interfaces.
# Render supplies PORT (usually 10000); local Docker defaults to 8080.
original="$config.goalazo-original"
if [ ! -f "$original" ]; then cp "$config" "$original"; fi
grep -q 'port="8080"' "$original" || { echo "Expected Tomcat HTTP connector not found" >&2; exit 1; }
sed "s/port=\"8080\"/port=\"$port\"/" "$original" > "$config"
exec "$CATALINA_HOME/bin/catalina.sh" run
