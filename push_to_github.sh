#!/usr/bin/env bash
# Usage: ./push_to_github.sh https://github.com/<your-username>/<repo-name>.git
# Create an empty repo on github.com first (no README/.gitignore), then run this.
set -e
[ -z "$1" ] && { echo "Usage: $0 <repo-url>"; exit 1; }
git init -q
git add .
git commit -q -m "India Builds Atlas: native Kotlin + Jetpack Compose app"
git branch -M main
git remote add origin "$1"
git push -u origin main
