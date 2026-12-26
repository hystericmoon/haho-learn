# Mini games plan

Full plan with playable sketches (private): https://claude.ai/artifact/Afov3BAF9cAe13KAGycnpZ

## Order
1. Susun Batik: on `main`, released in v1.28 (not yet tried on the old tablet)
2. Congklak: on `main`, released in v1.28 (PR #14, PR #16, not yet tried on the old tablet)
3. Engklek: on `main`, released in v1.28 (PR #15, not yet tried on the old tablet)
4. Layangan: on `main`, released in v1.28 (PR #17, not yet tried on the old tablet)
5. Dam-daman: on `main`, released in v1.28 (PR #18, not yet tried on the old tablet)
6. Kelereng: built locally on `feat/kelereng-game` (not yet merged or released)
7. Then Bola Bekel

Other ideas: Layar Nusantara, Jalur Air, Warung Haho.

## Play tickets
- One ticket for finishing the daily mission or a new topic. At most two a day.
- Finishing counts, not the score. Stars are never spent.
- Parents get a per-game on/off switch and a shared daily limit (1 or 2 new games per day, default 2; shown as "1 permainan" / "2 permainan").
- Tickets are earned while at least one game is on. One ticket opens one new game of any kind and is spent on its first move. An unfinished game is always free to continue. At most two tickets are kept.
- Repeats, review sessions and mistake practice earn nothing.
- Kept on the device per child, not synced. Rules in `PlayTicketEngine.kt`, connected in `HahoViewModel.kt`.

## After the owner pushes a new game to `main`
Build one game at a time. Compare the push with the commit before it. Expected: one package under `com.example.games`, resources with the game's own prefix, tests, one host file, and small edits for `AppScreen` and the Studio tile. Question anything else, above all Gradle, signing, Firebase, `.github/`, version numbers and lesson content.

Check: no eyes or faces in any image, the rules tests, no network or storage code in the game, WebP sizes, more than one finger on the screen, phone landscape, rotation, TalkBack, and dragging on the old tablet.

Then connect tickets the way `SusunBatikHost.kt` and `CongklakHost.kt` do: `canStartRound`, `onRoundStarted`, `startInCollection`, `dailyLimitReached`. Tickets and the daily limit are shared by all games (`play_tickets_*` and `susun_batik_limit_*`, preserved for existing children), with a separate parent switch per game.

Do this on a new branch and PR. Release only when the owner says so: raising the version number publishes the update.
