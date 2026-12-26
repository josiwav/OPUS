# Source in ia2-glass-start.sh after preparing the isolated AVD.
[[ ${RUNNER_ENVIRONMENT:-} == github-hosted && $ANDROID_SERIAL == emulator-5554 ]]
python3 - "$RUNNER_TEMP" "$pkg" <<'PY'
from pathlib import Path
import json, sys, wave
tmp=Path(sys.argv[1])
with wave.open(str(tmp/'silence.wav'),'wb') as sample:
    sample.setparams((1,2,8000,0,'NONE','NONE'))
    sample.writeframes(bytes(8000*2*10))
track=dict(id='local:ia2-fixture',title='IA2Fixture',artists=[],duration=10,
           localUri=f'file:///data/user/0/{sys.argv[2]}/files/silence.wav')
(tmp/'playback_queue.json').write_text(json.dumps(dict(title='IA2',entries=[track],index=0,position=0)))
PY
for file in playback_queue.json silence.wav; do
  adb shell -T run-as "$pkg" tee "files/$file" < "$RUNNER_TEMP/$file" >/dev/null
done
