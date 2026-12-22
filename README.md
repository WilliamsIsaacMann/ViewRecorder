# View Recorder

A client-side Minecraft 1.20.1 Forge mod that records your in-game view as a
numbered frame sequence, so you can turn it into video with ffmpeg.

## How it works

- **F9** starts recording, **F9** again stops it.
- While any GUI screen is open (inventory, chat, pause menu, ...) nothing is
  captured. The session keeps running and resumes when you close the screen.
  Frame numbering stays continuous, so GUI time is simply excised from the
  final video.
- Frames are written to
  `recordings/recording-<timestamp>/frames/000001.jpg` plus `metadata.json` and
  a `frames.csv` timestamp log.
- By default the capture happens right before the HUD is drawn (world and hand
  only - no hotbar, crosshair or chat). Set `captureHud` to `true` to record the
  whole screen instead; frames with an open screen are always skipped.
- **Loop auto-stop**: the first captured frame is the loop anchor. After a
  5 second warm-up the mod keeps recording until a frame both matches the anchor
  (>= 99% of thumbnail cells within 8 brightness levels) and differs from it by
  at most 1.5x one ordinary frame step - the step size is learned from the
  recording itself, so a slowly drifting scene cannot trigger an early stop.
  A live action-bar line shows the current match percentage. The matching frame
  is not saved, so the sequence loops cleanly. Tune `loopWarmupSeconds`,
  `loopMatchPercent`, `loopCellTolerance`, `loopMatchRatio`, or set
  `loopAutoStop` to `false` to disable.

## Turning frames into video

```bash
python3 tools/frames_to_mp4.py recordings/recording-20261221-180000
```

The MP4 lands in `recordings/exported/`. Requires `ffmpeg`.

## Configuration

`config/viewrecorder.json` (created on first launch):

| Key | Default | Meaning |
|---|---|---|
| `captureFps` | 20 | frames captured per second while recording |
| `imageFormat` | `jpg` | `jpg` or `png` |
| `jpegQuality` | 0.9 | JPEG quality, 0.1 - 1.0 |
| `outputDirectory` | `recordings` | relative to the game directory |
| `queueCapacity` | 4 | frames buffered for the writer thread |
| `captureHud` | false | record the HUD too (hotbar, crosshair, chat) |
| `loopAutoStop` | true | stop when the scene matches the first frame |
| `loopWarmupSeconds` | 5 | seconds before loop matching starts |
| `loopMatchPercent` | 99.0 | thumbnail-cell match required to stop |
| `loopCellTolerance` | 8 | brightness difference treated as a matching cell |
| `loopMatchRatio` | 1.5 | allowed anchor difference in units of one frame step |

Frames are encoded and written on a background thread with a bounded queue; if
the disk cannot keep up, the newest frames are dropped and counted in
`metadata.json` instead of stalling the game.

## Layout

- `1.12.2-forge/` - the Forge 1.12.2 variant (ForgeGradle 2.3, Forge 14.23.5.2847,
  stable_39 mappings, Gradle 4.10.3, Java 8). This is the variant the user asked for.
- `1.20.1-forge/` - the earlier Forge 1.20.1 variant (ForgeGradle 6.0.54, Forge 47.4.20,
  official mappings, Gradle 8.14.5, Java 17, MixinGradle 0.7.38).
- `.github/workflows/build.yml` - CI builds both variants on GitHub Actions.
- `tools/frames_to_mp4.py` - frame sequence to MP4.

## Building

All builds run on GitHub Actions, never locally. Download the jar from the
workflow artifacts.

## License

MIT
