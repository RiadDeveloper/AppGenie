# ==============================================================================
# Stage 1: Build AppGenie (App Inventor)
# ==============================================================================
FROM eclipse-temurin:17-jdk-jammy AS builder

ARG GITHUB_TOKEN

ENV DEBIAN_FRONTEND=noninteractive

RUN apt-get update && apt-get install -y --no-install-recommends \
    ant \
    git \
    python3 \
    python-is-python3 \
    unzip \
    ca-certificates \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Copy files from local build context (VPS, Docker Compose, or local machine)
COPY . /app

# If appinventor sources were not in build context (e.g. Railway CLI sparse upload), clone from Git
RUN if [ ! -d "/app/appinventor" ] || [ ! -f "/app/appinventor/build.xml" ]; then \
        echo "appinventor source not present in build context, cloning from Git..." && \
        git clone --depth 1 https://${GITHUB_TOKEN}@github.com/RiadDeveloper/AppGenie-Test-V2.git /tmp/repo && \
        cp -r /tmp/repo/* /app/ && \
        rm -rf /tmp/repo; \
    fi

# Build Auth Key and compile the web application & buildserver
WORKDIR /app/appinventor
RUN mkdir -p /root/.appinventor \
    && ant MakeAuthKey \
    && ant -Dgwt.maxmemory=3G noplay

# ==============================================================================
# Stage 2: Runtime Image (Portable for VPS, Docker Compose, Railway, etc.)
# ==============================================================================
FROM eclipse-temurin:17-jdk-jammy AS runner

ENV DEBIAN_FRONTEND=noninteractive
ENV CLOUDSDK_PYTHON=python3
ENV PORT=8888
ENV BUILD_PORT=9990
ENV BUILD_SERVER_MAX_MEMORY=1024m
ENV DATA_DIR=/app/data

RUN apt-get update && apt-get install -y --no-install-recommends \
    curl \
    python3 \
    python-is-python3 \
    ca-certificates \
    tar \
    unzip \
    && rm -rf /var/lib/apt/lists/*

# Install Google Cloud SDK and App Engine Java component directly via archive
RUN curl -sSL https://dl.google.com/dl/cloudsdk/channels/rapid/downloads/google-cloud-cli-linux-x86_64.tar.gz -o /tmp/gcloud.tar.gz \
    && tar -xzf /tmp/gcloud.tar.gz -C /opt \
    && rm /tmp/gcloud.tar.gz \
    && /opt/google-cloud-sdk/bin/gcloud config set core/disable_usage_reporting true \
    && /opt/google-cloud-sdk/bin/gcloud config set component_manager/disable_update_check true \
    && /opt/google-cloud-sdk/bin/gcloud components install app-engine-java --quiet \
    && rm -rf /opt/google-cloud-sdk/.install/.backup

ENV PATH="/opt/google-cloud-sdk/bin:${PATH}"

# Ensure SDK binaries are executable
RUN chmod -R +x /opt/google-cloud-sdk/bin/

WORKDIR /app

# Copy compiled WAR, buildserver artifacts, and libraries from builder
COPY --from=builder /app/appinventor/appengine/build/war /app/appinventor/appengine/build/war
COPY --from=builder /app/appinventor/build /app/appinventor/build
COPY --from=builder /app/appinventor/buildserver /app/appinventor/buildserver
COPY --from=builder /app/appinventor/lib /app/appinventor/lib

# Setup persistent data directory
RUN mkdir -p /app/data /app/appinventor/build/buildserver/dexCache

# Copy entrypoint script
COPY --from=builder /app/entrypoint.sh /app/entrypoint.sh
RUN sed -i 's/\r$//' /app/entrypoint.sh && chmod +x /app/entrypoint.sh

# Web server (8888) and BuildServer (9990)
EXPOSE 8888 9990

ENTRYPOINT ["/bin/bash", "/app/entrypoint.sh"]
