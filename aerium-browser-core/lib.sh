# Copyright 2026 Aerium Browser
# SPDX-License-Identifier: GPL-3.0-only

SCRIPT_DIR=$(realpath "$(dirname "$0")")
export SCRIPT_DIR

set_keys() {
    local dir="$SCRIPT_DIR/keys"
    mkdir -p "$dir"
    local mode="${AERIUM_SIGNING_MODE:-auto}"
    if [ "$mode" = "debug" ] || { [ "$mode" = "auto" ] && { [ -z "${LOCAL_TEST_JKS:-}" ] || [ -z "${STORE_TEST_JKS:-}" ]; }; }; then
        local keytool_bin
        keytool_bin=$(command -v keytool || true)
        if [ -z "$keytool_bin" ]; then
            echo "[aerium] FATAL: keytool not found for debug keystore generation" >&2
            exit 1
        fi
        rm -f "$dir/test.jks"
        "$keytool_bin" -genkeypair -v \
            -keystore "$dir/test.jks" \
            -storetype JKS \
            -storepass android \
            -alias androiddebugkey \
            -keypass android \
            -keyalg RSA \
            -keysize 2048 \
            -validity 10000 \
            -dname "CN=Android Debug,O=Android,C=US" > /dev/null 2>&1
        cat > "$dir/local.properties" <<'EOF'
keyAlias=androiddebugkey
storePassword=android
keyPassword=android
EOF
        echo "[aerium] using generated Android debug keystore"
        unset LOCAL_TEST_JKS STORE_TEST_JKS
        return 0
    fi
    if [ -z "${LOCAL_TEST_JKS:-}" ] || [ -z "${STORE_TEST_JKS:-}" ]; then
        echo "[aerium] FATAL: LOCAL_TEST_JKS or STORE_TEST_JKS is not set for signing mode '$mode'" >&2
        exit 1
    fi
    printf '%s' "$LOCAL_TEST_JKS" | base64 -d > "$dir/local.properties"
    printf '%s' "$STORE_TEST_JKS" | base64 -d > "$dir/test.jks"
    unset LOCAL_TEST_JKS STORE_TEST_JKS
}

sign_apk() {
    local signer
    signer=$(ls -d "$ANDROID_HOME"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -n1)
    if [ -z "$signer" ]; then
        echo "[aerium] FATAL: apksigner not found under $ANDROID_HOME/build-tools" >&2
        exit 1
    fi
    (
        set -a
        . "$SCRIPT_DIR/keys/local.properties"
        "$signer" sign --ks "$SCRIPT_DIR/keys/test.jks" --ks-key-alias "$keyAlias" \
            --ks-pass "pass:$storePassword" --key-pass "pass:$keyPassword" --out "$2" "$1"
    ) || exit 1
}

sign_bundle() {
    local signer
    signer=$(command -v jarsigner || true)
    if [ -z "$signer" ]; then
        echo "[aerium] FATAL: jarsigner not found" >&2
        exit 1
    fi
    cp "$1" "$2"
    (
        set -a
        . "$SCRIPT_DIR/keys/local.properties"
        "$signer" -keystore "$SCRIPT_DIR/keys/test.jks" -storepass:env storePassword \
            -keypass:env keyPassword "$2" "$keyAlias" > /dev/null
        "$signer" -verify "$2" | grep -q 'jar verified'
    ) || {
        rm -f "$2"
        echo "[aerium] FATAL: the bundle could not be signed" >&2
        exit 1
    }
}
