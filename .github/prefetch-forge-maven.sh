#!/usr/bin/env bash
# Prefetch the Maven artifacts the Forge 1.20.1 build needs.
#
# ForgeGradle's mavenizer aborts any download that takes longer than 5 seconds,
# and maven.minecraftforge.net regularly needs longer than that on CI runners.
# This script downloads the artifacts with curl (long timeouts, retries) into
# the mavenizer cache and builds a small local Maven repository (jars + POMs)
# that Gradle can resolve against instead of hitting the network.
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MANIFEST="$DIR/forge-1.20.1-maven.txt"
MAVENIZER_CACHE="${MAVENIZER_CACHE:-${GRADLE_USER_HOME:-$HOME/.gradle}/caches/minecraftforge/forgegradle/mavenizer/caches/maven}"
LOCAL_REPO="${LOCAL_REPO:?LOCAL_REPO must point to the local Maven repository directory}"

FORGE_URL="https://maven.minecraftforge.net/"
MOJANG_URL="https://libraries.minecraft.net/"
CENTRAL_URL="https://repo.maven.apache.org/maven2/"

base_url() {
    case "$1" in
        forge|mcp-tools) echo "$FORGE_URL" ;;
        mojang) echo "$MOJANG_URL" ;;
        MavenRepo) echo "$CENTRAL_URL" ;;
        *) echo "unknown repository: $1" >&2; return 1 ;;
    esac
}

fetch_artifact() {
    local repo="$1" path="$2" dest url tmp
    dest="$MAVENIZER_CACHE/$repo/$path"
    if [ -s "$dest" ]; then
        return 0
    fi
    mkdir -p "$(dirname "$dest")"
    url="$(base_url "$repo")$path"
    tmp="$dest.part.$$"
    curl -fsSL --retry 8 --retry-all-errors --retry-delay 3 \
        --connect-timeout 30 --max-time 600 -o "$tmp" "$url"
    mv "$tmp" "$dest"
    echo "cached $repo/$path"
}

stage_artifact() {
    local repo="$1" path="$2" src dest tmp
    src="$MAVENIZER_CACHE/$repo/$path"
    dest="$LOCAL_REPO/$path"
    if [ -s "$dest" ]; then
        return 0
    fi
    mkdir -p "$(dirname "$dest")"
    tmp="$dest.tmp.$$"
    cp "$src" "$tmp"
    mv "$tmp" "$dest"
}

fetch_pom() {
    local repo="$1" path="$2" dir name pom dest base tmp
    case "$path" in
        *.jar) ;;
        *) return 0 ;;
    esac
    dir="$(dirname "$path")"
    name="$(basename "$path" .jar)"
    # Classifier jars (mergetool-1.1.7-api.jar, forge-...-universal.jar, netty
    # natives, ...) share the POM of their main artifact.
    name="$(echo "$name" | sed -E 's/-(api|fatjar|all|universal|sources|javadoc|natives-linux|natives-macos|natives-windows|natives-macos-arm64|natives-windows-arm64|natives-windows-x86|linux-x86_64|linux-aarch_64)$//')"
    pom="$dir/$name.pom"
    dest="$LOCAL_REPO/$pom"
    if [ -s "$dest" ]; then
        return 0
    fi
    mkdir -p "$(dirname "$dest")"
    for base in "$(base_url "$repo")" "$FORGE_URL" "$MOJANG_URL" "$CENTRAL_URL"; do
        tmp="$dest.part.$$"
        if curl -fsSL --retry 3 --retry-all-errors --retry-delay 2 \
            --connect-timeout 30 --max-time 180 -o "$tmp" "$base$pom"; then
            mv "$tmp" "$dest"
            return 0
        fi
        rm -f "$tmp"
    done
    echo "no pom for $repo/$path"
}

export MAVENIZER_CACHE LOCAL_REPO FORGE_URL MOJANG_URL CENTRAL_URL
export -f base_url fetch_artifact stage_artifact fetch_pom

# 1. Seed ForgeGradle's mavenizer cache so it finds these files locally.
xargs -P 8 -n 2 bash -c 'fetch_artifact "$1" "$2"' _ < "$MANIFEST"

# 2. Stage every artifact plus its POM in a local Maven repository for Gradle.
UNIQUE="$(mktemp)"
trap 'rm -f "$UNIQUE"' EXIT
awk '!seen[$2]++ {print $1, $2}' "$MANIFEST" | sort -k2 > "$UNIQUE"
xargs -P 8 -n 2 bash -c 'stage_artifact "$1" "$2"' _ < "$UNIQUE"
xargs -P 8 -n 2 bash -c 'fetch_pom "$1" "$2"' _ < "$UNIQUE"
echo "Forge maven artifacts are ready in $LOCAL_REPO"
