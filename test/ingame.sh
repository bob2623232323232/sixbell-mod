#!/bin/bash
# Starts a dev client on a virtual screen, makes a world, opens the panel and takes screenshots.
mkdir -p run shots
printf '%s\n' onboardAccessibility:false tutorialStep:none pauseOnLostFocus:false guiScale:2 narrator:0 joinedFirstServer:true renderDistance:2 simulationDistance:5 maxFps:30 > run/options.txt
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1
Xvfb :99 -screen 0 854x480x24 & sleep 3
env -u CI gradle --no-daemon runClient > game.log 2>&1 &
shot() { xdotool keydown F2; sleep 0.3; xdotool keyup F2; sleep 4; f=$(ls -t run/screenshots/*.png 2>/dev/null | head -1); if [ -n "$f" ]; then mv "$f" "shots/$1.png"; else import -window root "shots/$1.png"; fi; }
click() { xdotool mousemove "$1" "$2"; sleep 1; xdotool click 1; sleep 3; }
key() { xdotool keydown "$1"; sleep 0.3; xdotool keyup "$1"; sleep 3; }
for i in $(seq 90); do grep -q "textures/atlas/gui" game.log && break; sleep 5; done
sleep 25; shot 01-title
click 427 236; shot 02-singleplayer
click 268 450; sleep 60; shot 03-world
key Shift_R; shot 04-panel
key Escape
key t; xdotool type --delay 100 '/bal'; key Return; shot 05-bal
sleep 20; shot 06-later
key Shift_R; shot 07-panel-again
pkill -f KnotClient || true
