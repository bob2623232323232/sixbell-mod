#!/bin/bash
# Records a video: the Controls menu, then every tab.
mkdir -p run shots
printf '%s\n' onboardAccessibility:false tutorialStep:none pauseOnLostFocus:false guiScale:2 narrator:0 joinedFirstServer:true renderDistance:2 simulationDistance:5 maxFps:30 > run/options.txt
export DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1
Xvfb :99 -screen 0 1280x720x24 & sleep 3
env -u CI gradle --no-daemon runClient --args="--width 1280 --height 720" > game.log 2>&1 &
click() { xdotool mousemove "$1" "$2"; sleep 1; xdotool click 1; sleep 2; }
key() { xdotool keydown "$1"; sleep 0.3; xdotool keyup "$1"; sleep 3; }
for i in $(seq 90); do grep -q "textures/atlas/gui" game.log && break; sleep 5; done
sleep 25
ffmpeg -loglevel error -f x11grab -framerate 12 -video_size 1280x720 -i :99 -c:v libx264 -preset veryfast -crf 28 -pix_fmt yuv420p shots/demo.mp4 &
REC=$!
sleep 2
click 538 462
click 796 248
click 800 98
xdotool mousemove 640 360; for i in $(seq 400); do xdotool click 5; sleep 0.02; done; sleep 4; import -window root shots/keys.png
key Escape; key Escape; key Escape
click 640 296
click 480 688; sleep 45
key Shift_R
for n in $(seq -w 1 10); do import -window root "shots/tab-$n.png"; key Next; done
kill -INT $REC; wait $REC
pkill -f KnotClient || true
