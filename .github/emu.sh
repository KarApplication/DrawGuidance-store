timeout 200 adb install -r -g "$(find apks -name '*debug.apk' ! -name '*androidTest*' | head -1)"
timeout 100 adb install -r -g "$(find apks -name '*androidTest*.apk' | head -1)"
adb logcat -c
timeout 700 adb shell am instrument -w -r com.karapp.drawguidance.test/androidx.test.runner.AndroidJUnitRunner > out.txt 2>&1; echo "cikis $?"
timeout 60 adb logcat -d > log.txt
grep -E "DGVIDEO|DGSAVE" log.txt | cut -c1-250
grep -E "AndroidRuntime|FATAL|Video  |PageAnim" log.txt | cut -c1-260 | head -40
grep -E "MediaCodec|CCodec|ACodec|OMX" log.txt | grep -E " [EW] " | cut -c1-220 | sort | uniq | head -20
grep -vE "INSTRUMENTATION_STATUS: (id|numtests|current|class|stream)|STATUS_CODE" out.txt | cut -c1-300 | head -120
grep -q "^OK (" out.txt
