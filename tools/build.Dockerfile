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
# The Rust toolchain that builds the core. Keep RUST_VERSION equal to
# rust/rust-toolchain.toml, and the NDK and cargo-ndk equal to
# .github/actions/android-build-setup/action.yml.
ARG RUSTUP_VERSION=1.29.3
ARG RUSTUP_SHA256=b1c8cb14e30889e7e2999e6b69e62d9e9b9ffc0f4df8180564d306d9680e6c55
ARG RUST_VERSION=1.100.1
ARG NDK_VERSION=r29
ARG NDK_SHA256=4abbbcdc842f3d4879206e9695d52709603e52dd68d3c1fff04b3b5e7a308ecf
ARG CARGO_NDK_VERSION=4.1.2

ENV ANDROID_HOME=/opt/android-sdk
ENV ANDROID_NDK_HOME=/opt/android-ndk
ENV RUSTUP_HOME=/opt/rustup
ENV PATH=/opt/cargo/bin:${PATH}:${ANDROID_HOME}/cmdline-tools/latest/bin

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

RUN apt-get update \
 && apt-get install -y --no-install-recommends gcc libc6-dev \
 && rm -rf /var/lib/apt/lists/* \
 && curl -fsSL --retry 3 -o /tmp/rustup-init "https://static.rust-lang.org/rustup/archive/${RUSTUP_VERSION}/x86_64-unknown-linux-gnu/rustup-init" \
 && echo "${RUSTUP_SHA256}  /tmp/rustup-init" | sha256sum --check --strict \
 && chmod +x /tmp/rustup-init \
 && CARGO_HOME=/opt/cargo /tmp/rustup-init -y --no-modify-path --profile minimal --default-toolchain "${RUST_VERSION}" \
 && rm /tmp/rustup-init \
 && rustup target add --toolchain "${RUST_VERSION}" aarch64-linux-android x86_64-linux-android \
 && curl -fsSL --retry 3 -o /tmp/ndk.zip "https://dl.google.com/android/repository/android-ndk-${NDK_VERSION}-linux.zip" \
 && echo "${NDK_SHA256}  /tmp/ndk.zip" | sha256sum --check --strict \
 && unzip -q /tmp/ndk.zip -d /opt \
 && mv "/opt/android-ndk-${NDK_VERSION}" "${ANDROID_NDK_HOME}" \
 && rm /tmp/ndk.zip \
 && CARGO_HOME=/opt/cargo cargo install --locked cargo-ndk --version "${CARGO_NDK_VERSION}" \
 && rm -rf /opt/cargo/registry /opt/cargo/git

# Cargo's download caches live here; mount a volume to keep them.
ENV CARGO_HOME=/root/.cargo

WORKDIR /work
