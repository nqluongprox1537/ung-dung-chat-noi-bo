#!/usr/bin/env bash
cd "$(dirname "$0")/client" || exit 1
mvn javafx:run
