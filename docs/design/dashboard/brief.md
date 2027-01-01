# Brief: Beticon dashboard

Beticon is a betting game for football tournaments. Users predict the score of each Game (a Bet) and earn Points when the Result is known. The dashboard is the page a logged-in player lands on.

**Audience**: players of a private Beticon tournament among friends or colleagues, German-speaking (Swiss spelling, no ß). They open the app on the phone shortly before kick-off or after a Game, often for under a minute. The Host (who runs the tournament) is one of them.

**Main task**: on the dashboard, enter the Scorelines for the next Games before they kick off, and see where you stand.

**Questions**, ranked:
1. "Was muss ich noch tippen, und bis wann?"
2. "Auf welchem Rang bin ich, und hat sich etwas bewegt?"
3. "Was haben meine letzten Tipps gebracht?"

**Pattern of use**: daily during the tournament, several times on match days. Three to six Games per day, up to five shown for betting. Bets aren't compared with each other; Rankings are.

**Content**, by Tournament phase (Before, Running, Finished):
- **Running** (main state), in priority order: a greeting line that states the most important thing; a Host strip (admins only: open Applications, Games without a Result); an Application notice for players whose Application is pending (payment steps, "with your N Points you would be Nth") or denied, replacing the own standing; Games in play (locked Bet, no live score); the next five Games by kick-off with Scoreline entry that saves as you type (Games without a Bet are marked and counted, a link names how many more are open); Remaining Jokers (×2 and ×3, attached elsewhere, on the Tippschein), with a warning when the group-stage Games still open for betting are at most the unused Jokers plus five; the standing (Ranking, movement, Points, gap to the player above, short Leaderboard with the top three and the neighbours); the last five Results with the player's Bet, Points, Joker and a Points breakdown (winner/tie 5, home goals 2, guest goals 2, total goals 1, times the Joker), a "Resultat angepasst" mark on modified Results; four statistics with the all-player average; the Jackpot as a small line.
- **Before**: countdown to the first Game, Bet progress, the same next-Games block, Jackpot with the five paid places (40/25/20/10/5 %) and player count, Remaining Jokers. No Ranking or Results.
- **Finished**: final Ranking and Points, the five paid places with names and payouts (top three emphasised), the player's tournament in numbers, links to Leaderboard and Tippschein. No betting.
- Sample data is invented. It includes a very long username, a long Team name, players tied on Points, a Game without a Bet, a Bet with 0 Points and a wasted Joker, a modified Result and a half-entered Scoreline.

**Mode**: Redesign. German domain wording stays (Tippschein, Rangliste, Joker, Punkteverteilung). The header navigation is a plain frame and not part of the design.

**Main device**: phone-first. Desktop has two zones: a main column for Games and a side column for standing, a longer Leaderboard excerpt, Jokers and Jackpot; the Points breakdown is visible in the row; Scorelines can be tabbed through.

**Limits**: dark theme only. No live scores, no live connection. Jokers are not attached on the dashboard. Works from 320 px. Flags are simplified stand-ins.

**Success**: a player with three open Games sees that within a glance of opening the page and has all three entered without leaving it. Nobody has to log out to see the Jackpot.

**States**: a gap with no upcoming Games says so; when all shown Games are bet the heading says so; blocks with nothing to show (no Results yet, no Game in play) are hidden; loading shows placeholder shapes; a Game moves to "in play" at kick-off by the clock; data reloads when the tab comes back into view, and a failed reload or a failed save says so and can be retried.

**About the prototype**: `prototype.html` is the chosen design. At the bottom of the page a "Prototyp-Steuerung" (not part of the design) switches the Tournament phase, the Application status, the Host role, the state (loading, no next Games, first match day, outdated, load failed), two special cases (saving fails, Joker warning) and moves the clock forward. The same states are reachable by URL hash, e.g. `#phase=before&status=pending&host=1&scene=gap&fail=1&jw=1`.
