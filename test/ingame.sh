#!/bin/bash
# Screenshots every tab, the settings pages, and a theme built by clicking.
mkdir -p run shots
printf '%s\n' onboardAccessibility:false tutorialStep:none pauseOnLostFocus:false guiScale:2 narrator:0 joinedFirstServer:true renderDistance:2 simulationDistance:5 maxFps:30 > run/options.txt
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1
Xvfb :99 -screen 0 1280x720x24 & sleep 3
env -u CI gradle --no-daemon runClient --args="--width 1280 --height 720" > game.log 2>&1 &
click() { xdotool mousemove "$1" "$2"; sleep 1; xdotool click 1; sleep 3; }
key() { xdotool keydown "$1"; sleep 0.3; xdotool keyup "$1"; sleep 3; }
for i in $(seq 90); do grep -q "textures/atlas/gui" game.log && break; sleep 5; done
sleep 25
click 640 296
click 480 688; sleep 45
key Shift_R
for n in $(seq -w 1 9); do import -window root "shots/tab-$n.png"; key Next; done
key 5; import -window root shots/bot.png
click 588 104; import -window root shots/updates.png
key 8; import -window root shots/theme-before.png
# settings: keys 9, then click the chips
key 9; import -window root shots/set-main.png
pkill -f KnotClient || true
