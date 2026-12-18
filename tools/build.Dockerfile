FROM eclipse-temurin:21.0.13_9-jdk-noble@sha256:bc12ebd88ffa6dda0092940e179365b05aef8d813b867f9df5a1f168c9a44feb

# Android command-line tools 24.0, checked against its SHA-256.
ARG CMDLINE_TOOLS_BUILD=17093898
ARG CMDLINE_TOOLS_SHA256=c71a5ad028f8cd0ed744b0876beb0007f93d082a7ba3e215685bb2b6420da9d3
# The platform and build tools the app compiles with. Keep them equal to
# compileSdk and the build tools version AGP uses by default.
ARG PLATFORM=platforms;android-37.2
ARG BUILD_TOOLS=build-tools;36.0.0
ARG PLATFORM_REVISION=2
ARG BUILD_TOOLS_REVISION=36.0.0
ARG PLATFORM_TOOLS_REVISION=37.0.3

ENV ANDROID_HOME=/opt/android-sdk
ENV PATH=${PATH}:${ANDROID_HOME}/cmdline-tools/latest/bin

RUN apt-get update \
 && apt-get install -y --no-install-recommends unzip curl ca-certificates git \
 && rm -rf /var/lib/apt/lists/* \
 && curl -fsSL --retry 3 -o /tmp/clt.zip "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS_BUILD}_latest.zip" \
 && echo "${CMDLINE_TOOLS_SHA256}  /tmp/clt.zip" | sha256sum --check --strict \
 && mkdir -p ${ANDROID_HOME}/cmdline-tools \
 && unzip -q /tmp/clt.zip -d ${ANDROID_HOME}/cmdline-tools \
 && mv ${ANDROID_HOME}/cmdline-tools/cmdline-tools ${ANDROID_HOME}/cmdline-tools/latest \
 && rm /tmp/clt.zip \
 && yes | sdkmanager --licenses > /dev/null \
 && sdkmanager --install "platform-tools" "${PLATFORM}" "${BUILD_TOOLS}" > /dev/null \
 && install -d -m 0700 /root/.android \
 && test "$(sed -n "s/^Pkg.Revision=//p" ${ANDROID_HOME}/platforms/android-37.2/source.properties)" = "${PLATFORM_REVISION}" \
 && test "$(sed -n "s/^Pkg.Revision=//p" ${ANDROID_HOME}/build-tools/36.0.0/source.properties)" = "${BUILD_TOOLS_REVISION}" \
 && test "$(sed -n "s/^Pkg.Revision=//p" ${ANDROID_HOME}/platform-tools/source.properties)" = "${PLATFORM_TOOLS_REVISION}"

WORKDIR /work
