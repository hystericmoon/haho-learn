# Haho Learn: load every picture at the size the screen needs

Worktree `/home/user/wt-sharp`, branch `claude/app-sharp-pictures`. Read `CLAUDE.md` and `.claude/rules/ui.md` first.
Why: all pictures are being redrawn 2 to 4 times larger, so that they are razor sharp on 3200x2136 tablets. Loaded whole, they would fill the memory of the 1 to 2 GB tablets the app is made for. Today `painterResource` decodes the whole file, and the caches round DOWN below the needed size (soft pictures).

## Decided design
1. New `app/src/main/java/com/example/ui/components/Picture.kt`:
   - `internal fun pictureSample(srcW, srcH, needW, needH): Int`: the largest power of two (1, 2, 4 ...) for which the decoded picture still has at least as many pixels as are drawn on BOTH axes that matter (for Crop the larger scale, for Fit the smaller). One rule for the whole app.
   - `@Composable fun rememberPicture(@DrawableRes id: Int): Painter`: a drop-in for `painterResource` on big raster pictures. Its intrinsic size comes from the bounds only (same value painterResource gives, drawable-nodpi: 1 px = 1 px), so layouts do not move. When it is drawn it knows the size in pixels, picks the sample, and takes the bitmap from the cache.
   - Small results (up to about 0.6 megapixel after sampling) load right away on first draw, so icons never flash. Larger ones load on `Dispatchers.IO`; until then nothing is drawn (the surface colour under it shows), then they appear; no looping or long fade. In tests/previews (`LocalInspectionMode`, or Robolectric: look for how other code here does it) always load right away so screenshots are complete.
   - One LruCache for the process, measured in bytes: 1/8 of the app's memory class, at most 48 MB; 1/10 on `isLowRamDevice`. Key = id. A bitmap already loaded with more pixels serves smaller uses too; one with fewer is replaced. Never recycle a bitmap that may be on screen. `onTrimMemory(RUNNING_LOW or higher, UI_HIDDEN)` clears it.
   - On `isLowRamDevice`, or when the screen's shortest side is under 800 px, a FULL SCREEN picture may use half the pixels it needs (sample one step more) only if it would otherwise be over 8 MB. Everything else stays sharp.
   - Drawn with `FilterQuality.Medium` when shrunk (mipmaps where available; `bitmap.setHasMipMap(true)` helps heavy shrinking), Low at 1:1.
2. Replace `painterResource` by `rememberPicture` for every raster picture (`clay_*`, `st_*`, `ill_*`, `story_*`, `*_tile*`, game sprites, logos). VectorDrawables and `tex_*` stay. Pictures behind variables (`resId`, `iconRes`, `artworkRes`) too, when they are rasters.
3. The seven `*ArtCache.kt` in `games/`: use `pictureSample` with the size the board really draws. Look for HARD-CODED source pixels (rectangles, offsets, widths of the old files): they must become fractions of the decoded picture, because the files change size (new sizes: backgrounds 2560x1600 / 1600x2560, wood 2560x1280, cloths 2560x1600, map 3200x1800, sprites 384, house/sandal/spool 512, cloud 768x384, batik tiles 512, `*_tile` 1024; same proportions as now unless noted). List each such spot in the report.
4. `HahoKidShip.kt` (line ~331) and `HahoKidFigure.kt` (~139 to 173): same rule: shrink only when the result still has at least the pixels drawn; figure cache 2 MB low / 12 MB otherwise. Their files will double in size later, and the `SHEET_UNIT` index scheme must keep working.
5. Delete these unused files after checking nothing refers to them: clay_books_abacus, clay_cloud_a, clay_cloud_b, clay_hero_boat, clay_hero_ship, clay_sky_plane, clay_world_ocean_bg, clay_world_study_bg.
6. Tests: unit tests for `pictureSample` (never below need, never above 2x need per axis unless sample 1, odd sizes); a Compose/Robolectric test that `rememberPicture` keeps the intrinsic size and that a big source drawn small is decoded small; and a `PictureSharpnessTest` with a table of the largest size each family is drawn at (phone 1080x2400 at 3x, tablet 2560x1600, tablet 3200x2136), which fails when a file has fewer pixels than drawn. The new files are not in this branch: make that test read a list and print today's failures without failing the build behind `HAHO_STRICT_PICTURES=1`; I switch it on after merging the pictures.
7. No version change, no copy changes, no new library.

## Work rules
4 busy cores, 16 GB: one Gradle run at a time on this machine. Another run may be going in `/home/user/wt-app`: check with `pgrep -af gradle-wrapper` and wait for it to end before you start yours (up to 15 minutes, then ask). Fast full run: `./gradlew -q -I /tmp/claude-0/s/348607242127/scratchpad/par.gradle :app:testDebugUnitTest`. Kill only processes you started. Commit locally in sensible steps with the trailer lines used by the last commits (`git log -1`), do not push.
Look yourself (Read tool) at real screens on phone and tablet: Hari Ini, lesson list, Studio, sticker board, a story, login, each game's board. Before and after must look the same or sharper, with nothing moved.
Save montages in `/tmp/claude-0/s/348607242127/scratchpad/sharp/`.

## Report
Short: what changed, hard-coded spots found, test numbers, memory used by the largest screen before/after, pictures, what you did not check.
