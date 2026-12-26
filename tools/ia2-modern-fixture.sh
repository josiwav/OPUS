# Modern mode is stored outside DataStore. Vintage does not draw Liquid Glass.
[[ ${RUNNER_ENVIRONMENT:-} == github-hosted && $ANDROID_SERIAL == emulator-5554 ]]
adb shell run-as "$pkg" mkdir -p shared_prefs
printf '%s\n' '<map><boolean name="vintage" value="false" /></map>' > "$RUNNER_TEMP/mode.xml"
adb shell -T run-as "$pkg" tee shared_prefs/opus_interface_mode.xml < "$RUNNER_TEMP/mode.xml" >/dev/null
adb shell -T run-as "$pkg" cat shared_prefs/opus_interface_mode.xml | cmp - "$RUNNER_TEMP/mode.xml"
