#!/bin/sh
set -eu

# Render/Neon provide postgres:// or postgresql:// URLs — convert for Spring.
if [ -n "${DATABASE_URL:-}" ]; then
  raw="$DATABASE_URL"
  raw=$(echo "$raw" | sed -e 's|^postgres://|postgresql://|')
  # postgresql://user:pass@host:port/db?sslmode=require
  without_scheme=${raw#postgresql://}
  userinfo=${without_scheme%%@*}
  hostpath=${without_scheme#*@}
  DB_USER=${userinfo%%:*}
  DB_PASSWORD=${userinfo#*:}
  hostport=${hostpath%%/*}
  dbname_and_query=${hostpath#*/}
  dbname=${dbname_and_query%%\?*}
  query=
  case "$dbname_and_query" in
    *\?*) query="?${dbname_and_query#*\?}" ;;
  esac

  export DB_USER
  export DB_PASSWORD
  export DB_URL="jdbc:postgresql://${hostport}/${dbname}${query}"
  export DB_DRIVER=org.postgresql.Driver
  echo "Configured datasource from DATABASE_URL"
fi

# Render injects PORT
export PORT="${PORT:-8080}"

exec java -jar /app/app.jar
