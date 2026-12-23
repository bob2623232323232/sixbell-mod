#!/bin/bash
# Records a video of a dev client going through every tab of the panel.
mkdir -p run shots
printf '%s\n' onboardAccessibility:false tutorialStep:none pauseOnLostFocus:false guiScale:2 narrator:0 joinedFirstServer:true renderDistance:2 simulationDistance:5 maxFps:30 > run/options.txt
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1
Xvfb :99 -screen 0 1280x720x24 & sleep 3
env -u CI gradle --no-daemon runClient --args="--width 1280 --height 720" > game.log 2>&1 &
click() { xdotool mousemove "$1" "$2"; sleep 1; xdotool click 1; sleep 3; }
key() { xdotool keydown "$1"; sleep 0.3; xdotool keyup "$1"; sleep 4; }
for i in $(seq 90); do grep -q "textures/atlas/gui" game.log && break; sleep 5; done
sleep 25
ffmpeg -loglevel error -f x11grab -framerate 12 -video_size 1280x720 -i :99 -c:v libx264 -preset veryfast -crf 28 -pix_fmt yuv420p shots/tabs.mp4 &
REC=$!
sleep 3
click 640 296
click 480 688; sleep 45
key Shift_R
for n in $(seq -w 1 17); do import -window root "shots/tab-$n.png"; key Next; done
sleep 2
kill -INT $REC; wait $REC
pkill -f KnotClient || true
