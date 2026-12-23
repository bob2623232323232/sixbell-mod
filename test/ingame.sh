#!/bin/bash
# Screenshots the Controls menu and every tab.
mkdir -p run shots
printf '%s\n' onboardAccessibility:false tutorialStep:none pauseOnLostFocus:false guiScale:2 narrator:0 joinedFirstServer:true renderDistance:2 simulationDistance:5 maxFps:30 > run/options.txt
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1
Xvfb :99 -screen 0 1280x720x24 & sleep 3
env -u CI gradle --no-daemon runClient --args="--width 1280 --height 720" > game.log 2>&1 &
click() { xdotool mousemove "$1" "$2"; sleep 1; xdotool click 1; sleep 3; }
key() { xdotool keydown "$1"; sleep 0.3; xdotool keyup "$1"; sleep 4; }
shot() { import -window root "shots/$1.png"; }
for i in $(seq 90); do grep -q "textures/atlas/gui" game.log && break; sleep 5; done
sleep 25
click 538 462; shot a-options
click 796 248; shot b-controls
click 800 98; shot c-keybinds
xdotool mousemove 640 360; for i in $(seq 400); do xdotool click 5; sleep 0.05; done; sleep 4; shot d-keybinds-bottom
pkill -f KnotClient || true
