# Mini games plan

Full plan with playable sketches (private): https://claude.ai/artifact/Afov3BAF9cAe13KAGycnpZ

## Order
1. Susun Batik: built in Google AI Studio, then repaired and connected to play tickets
2. Congklak: prompt ready in `docs/prompts/congklak/PROMPT.md`
3. Layangan, after a speed test on the old tablet
4. Then Engklek (prompt ready in `docs/prompts/engklek/PROMPT.md`), Dam-daman, Kelereng, Bola Bekel

Other ideas: Layar Nusantara, Jalur Air, Warung Haho.

## Play tickets
- One ticket for finishing the daily mission or a new topic. At most two a day.
- Finishing counts, not the score. Stars are never spent.
- Parents get an on/off switch and a daily limit (1 or 2 new cloths, default 2).
- One ticket opens one new game and is spent on its first move. An unfinished game is always free to continue. At most two are kept.
- Repeats, review sessions and mistake practice earn nothing.
- Kept on the device per child, not synced. Rules in `PlayTicketEngine.kt`, connected in `HahoViewModel.kt`.

## After the owner pushes a new game to `main`
Build one game at a time. Compare the push with the commit before it. Expected: one package under `com.example.games`, resources with the game's own prefix, tests, one host file, and small edits for `AppScreen` and the Studio tile. Question anything else, above all Gradle, signing, Firebase, `.github/`, version numbers and lesson content.

Check: no eyes or faces in any image, the rules tests, no network or storage code in the game, WebP sizes, more than one finger on the screen, phone landscape, rotation, TalkBack, and dragging on the old tablet.

Then connect tickets the way `SusunBatikHost.kt` does: `canStartRound`, `onRoundStarted`, `startInCollection`, `dailyLimitReached`. Tickets and the daily limit are named after Susun Batik today; decide how games share them when the second game arrives.

Do this on a new branch and PR. Release only when the owner says so: raising the version number publishes the update.
