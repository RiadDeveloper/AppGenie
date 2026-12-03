#!/bin/bash
set -e

PORT="${PORT:-8888}"
BUILD_PORT="${BUILD_PORT:-9990}"
BUILD_SERVER_MAX_MEMORY="${BUILD_SERVER_MAX_MEMORY:-1024m}"
DATA_DIR="${DATA_DIR:-/app/data}"

# Export APPENGINE_HOST and BUILD_SERVER_HOST so all components agree on host:port
export APPENGINE_HOST="${APPENGINE_HOST:-localhost:${PORT}}"
export BUILD_SERVER_HOST="${BUILD_SERVER_HOST:-localhost:${BUILD_PORT}}"

# Ensure persistence and cache directories exist
mkdir -p "${DATA_DIR}"
mkdir -p /app/appinventor/build/buildserver/dexCache

# Java binary for BuildServer (uses Java 17)
JAVA_CMD="java"

# Start BuildServer in the background so APK compilation functions properly
if [ -d "/app/appinventor/buildserver/build/run/lib" ]; then
    echo "Starting App Inventor BuildServer on port ${BUILD_PORT} using ${JAVA_CMD}..."
    (
        cd /app/appinventor/buildserver/build/run/lib
        "$JAVA_CMD" -Xmx${BUILD_SERVER_MAX_MEMORY} -Dfile.encoding=UTF-8 -Dkeystore.pkcs12.legacy=true -Djava.awt.headless=true \
             -cp "*" com.google.appinventor.buildserver.BuildServer \
             --dexCacheDir /app/appinventor/build/buildserver/dexCache \
             --shutdownToken token \
             --port "${BUILD_PORT}"
    ) &
    BUILDSERVER_PID=$!
    echo "BuildServer started with PID ${BUILDSERVER_PID}."
fi

# Clean shutdown handler
trap "kill -TERM \$BUILDSERVER_PID 2>/dev/null || true" SIGTERM SIGINT

cd /app/appinventor
echo "Starting App Inventor Web Server on 0.0.0.0:${PORT} (BuildServer: ${BUILD_SERVER_HOST}, Callback: ${APPENGINE_HOST})..."
exec java_dev_appserver.sh --port="${PORT}" --address=0.0.0.0 --disable_update_check --generated_dir="${DATA_DIR}" \
    --jvm_flag="-Dappengine.host=${APPENGINE_HOST}" \
    --jvm_flag="-Dbuild.server.host=${BUILD_SERVER_HOST}" \
    appengine/build/war/
