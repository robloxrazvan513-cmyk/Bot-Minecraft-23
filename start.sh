#!/usr/bin/env bash
cd /opt/minecraft/server || exit 1
while true; do
  java -Xms2G -Xmx4G -jar paper.jar nogui
  if [ -f plugins/HunternetworkBot/stop-requested ]; then
    rm -f plugins/HunternetworkBot/stop-requested
    echo "Oprire intentionata; nu repornesc."
    exit 0
  fi
  echo "Serverul s-a inchis; repornesc in 5 secunde..."
  sleep 5
done
