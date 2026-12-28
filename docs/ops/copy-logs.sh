#!/bin/bash
# Copy of /home/dp_ua/bots/logs/copy_logs.sh from the prod host (root crontab: */15 * * * *).
# Copies the log volume of the iks-bot container to a plain directory; files that were deleted from the volume stay in
# the destination (cp does not delete), and every copy gets the time of the copy as its modification time.

DEST_DIR="/home/dp_ua/bots/logs/iks-bot"
SOURCE_DIR="/var/lib/docker/volumes/iks-bot_bot-data/_data"

if [ ! -d "$DEST_DIR" ]; then
    mkdir -p "$DEST_DIR"
    chmod 755 "$DEST_DIR"
fi

if [ -d "$SOURCE_DIR" ]; then
    cp -r "$SOURCE_DIR"/* "$DEST_DIR/"

    # set 644 access
    find "$DEST_DIR" -type f -exec chmod 644 {} \;
else
    echo "Error: Source directory not found: $SOURCE_DIR"
    exit 1
fi
