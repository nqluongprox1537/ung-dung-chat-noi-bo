#!/usr/bin/env bash
cd "$(dirname "$0")/server" || exit 1
mvn clean package
java -jar target/intrachat-server.jar
