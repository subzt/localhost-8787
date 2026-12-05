# Full-library lyrics

The current full-library job searches **published lyrics only**, as requested. It does not generate singing transcriptions. The user explicitly approved sending track titles, artist names, album names and durations to LRCLIB. Audio is downloaded only from the user's phone to this computer for local GPU alignment.

The active job directory is `../../tmp/lyrics-complete-2026-10-22/`. `process.json` identifies the hidden background driver, `progress.json` records live per-status counts, and `run.log` / `run-errors.log` record its activity. `results/` contains a resumable record for each track; `before/` contains the original documents before changes. `existing/` and `inventory.json` are baseline inventory snapshots, not current coverage after conversion.

The initial fast snapshot contained 7,080 tracks and the resumed run includes 7,081. The driver checks for library additions after a pass and includes them in another round. Terminal unresolved states distinguish absent published matches, instrumental recordings, plain lyrics whose alignment was unreliable, retained line timing, and partially timed documents. A completed pass does not mean every song has published lyrics or reliable timing for every word.

`inventory.py` uses the paired phone API's `?lookup=0` option, added in this increment, to read existing lyrics without serial online searches on the phone. `complete.py` performs rate-limited, cached LRCLIB queries with title, artist, duration and version checks. It preserves existing timed lines, uses local Demucs/MMS_FA alignment, romanizes non-Latin text for the acoustic model, and retains the original displayed script. Original-script words are kept whole when syllable boundaries cannot be mapped reliably. Whole-recording alignment can recover plain lyrics and incorrect untimed line starts without fabricating gap times.

USB forwarding for the explicitly selected phone is restored automatically after reconnection. The worker waits for an unavailable phone rather than abandoning the whole run. Expired pairing stops the job; it does not create a new pairing. Keep the phone connected, its Localhost 8787 server on, and the computer awake for the long pass.

To resume the same job after its process has stopped, from the repository root:

```powershell
tools/lyrics-align/venv/Scripts/python.exe -W ignore -u tools/lyrics-align/run_full.py --phone 127.0.0.1:48787 --serial ce292b41 --out tmp/lyrics-complete-2026-10-22
```

Do not start another copy while the background process is active. `test_complete.py` verifies matching, wrong-version rejection, partial timing classification, preservation of existing word times, and original-script output without network access.
