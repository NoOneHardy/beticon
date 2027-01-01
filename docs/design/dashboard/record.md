# Record: Beticon dashboard design

Design run of 2026-12-31 to 2027-01-01. Three prototypes were built on the same content and data; A was chosen.

## Why this one won

The user picked A ("I like A the best") over B (one Game in focus on a two-sided scoreboard) and C (all Games on one dense board with a points axis). Nothing was borrowed from B or C.

Changes the user asked for after choosing:

- **Games in play at the top**, above the next Games ("move the live game to the top").
- **Look**: a more futuristic version with depth, shadows and a technical typeface was tried twice and rejected ("too much", then "revert the design completely"). The look is the first version of A: dark grey, green accent, Inter.

A's own idea is the points strip in the latest Results: four segments (5, 2, 2, 1) that light up for what a Bet got right.

## States

| State | When it occurs | What it shows |
|---|---|---|
| Running, approved | Tournament phase Running, Application approved | Greeting with the next deadline; Games in play; next five Games with Scoreline entry; Remaining Jokers; standing with short Leaderboard (ten places on desktop); last five Results; statistics; Jackpot line |
| Before | Until the first Game kicks off | Countdown, Bet progress, next-Games block, Jackpot with the five paid places, Remaining Jokers. No standing, Results or statistics |
| Finished | Every Game has a Result | Final Ranking and Points, own payout if any, the five paid places with names, the tournament in numbers, links to Leaderboard and Tippschein. No betting |
| Application pending | Not yet approved | Notice under the greeting with the payment steps and (in Running) "Mit deinen N Punkten wärst du auf Rang N"; the standing block shows the Leaderboard without the player |
| Application denied | Denied by the Host | Notice "Deine Teilnahme wurde abgelehnt", own Points, no would-be Ranking |
| Host | User is an admin | Strip with open Applications and Games without a Result |
| All shown Games bet | Every one of the next five has a Bet | Heading "Nächste Spiele getippt"; greeting names how many further Games are open |
| No next Games (gap) | Running, but the next Games are not entered yet | Block stays with "Nächste Spiele noch nicht bekannt"; greeting says the same |
| First match day | Running, no Result yet | Results and statistics hidden; standing says "Die Rangliste startet mit dem ersten Resultat." |
| No Game in play | Nothing kicked off without a Result | Block hidden |
| Loading | First load and reload | Placeholder shapes of the blocks |
| Load failed | The dashboard data can't be loaded | Message with "Erneut laden" in place of the dashboard |
| Outdated | A reload (tab back in view) failed while old data is shown | Line under the greeting with the time of the data and "Erneut versuchen" |
| Joker warning | Group-stage Games still open for betting ≤ unused Jokers + 5 | Amber outline on the Joker display and "Nur noch N Gruppenspiele für deinen Joker" |
| Kick-off while editing | A Game kicks off while its row has focus or a half-entered Scoreline | The row stays in place for this visit, locked, with "Angepfiffen, Tipp gesperrt"; announced. On the next load it is under "Läuft" |
| Kick-off otherwise | A Game's kick-off passes by the clock | The row moves to "Läuft"; the next Game moves into the list |
| Long text | Long Team name or username | Team names wrap; usernames are cut with an ellipsis |

Not applicable: "no results for a filter or search" (the dashboard has neither).

## Controls

| Control | What it does | Failure and undo |
|---|---|---|
| Scoreline box (two per Game) | Accepts up to two digits. A complete Scoreline saves at once: "speichert …", then "gespeichert". The open count, greeting, lead marker and Remaining Jokers update | Save fails: row turns red with "nicht gespeichert", keeps the digits, offers "Erneut versuchen". One box emptied on a saved Bet: "Änderung unvollständig, gespeichert bleibt x:y"; the saved Bet and its Joker stay in force. Both boxes emptied: the Bet is removed ("Tipp entfernt", with "Joker ×n wieder frei" if it had one) |
| Rückgängig | Restores a Bet removed by emptying both boxes, with its Joker; focus returns to the Game's first box | Shown only right after a removal |
| Erneut versuchen (row) | Saves the kept Scoreline again | Fails the same way while saving is down |
| Punkteverteilung (phone) | Opens the Points breakdown of a Result. On desktop the breakdown is always visible | None |
| Joker display | Link to the Tippschein, where Jokers are attached | None |
| "N weitere offene Spiele im Tippschein" | Link to the Tippschein | None |
| Ganze Rangliste, Mein Tippschein ansehen | Links | None |
| Host strip links | Links to the admin pages for Applications and Results | None |
| Erneut laden / Erneut versuchen (page) | Reloads the dashboard data; focus moves to the greeting | Fails back into the same state |

## Review

A Light Review of A, B and C found no Blocking Failure. A Detailed Review of the chosen prototype found 1 Blocking, 5 Major and 8 Minor findings.

Fixed and retested:

- **Blocking**: correcting a saved Bet with Backspace deleted it and dropped its Joker. A saved Bet now stays in force until a complete Scoreline replaces it.
- **Major**: a half-entered Scoreline vanished at kick-off (now locked in place with a message); the in-play card read as a live score (now "Dein Tipp 2:0" as a label, no pulsing dot, no large digits); status and Rückgängig overflowed the row on wide desktop; the missing box of a half-entered Scoreline was nearly invisible (amber outline, and all box borders now reach 3:1); Results could not be told apart by screen readers (each row now reads "Dein Tipp x:y, Resultat x:y, N Punkte").
- **Minor**: greeting contradicting the open count; rows jumping while typing on the phone; the lead marker staying on a saved Game; recovery buttons before the boxes in tab order; the pulsing dot; the open count in green (now amber) and the Joker star in amber (now neutral); redundant heading text; Scoreline boxes named without their Game.

## Open findings

- **Kick-off lock on wide desktop** (≥ 1200 px): the lock message sits on a second line, so the rows below move down by about 19 px at that moment. On the phone nothing moves.
- **600 to 899 px**: the phone layout is used, capped at 620 px wide. Scoreline boxes are still up to about 450 px from the Team names. A one-line row from about 700 px would be better.
- **Green still has several jobs**: key figures, saved, hits and the player's own row.
- **Rows are not labelled groups** for assistive technology; each Scoreline box carries the Game in its own name instead.
- **Unverified**: text-only zoom; the reload when the tab comes back into view (the prototype only shows its failure states); reading with a real screen reader.
- **Reviewer's opinion, not acted on**: on desktop the raised standing panel draws more attention than the Games list; the look is calm but ordinary, with football present mainly through the flags.

## For the implementer

This Prototype shows look and behavior; its code is throwaway. Delete `prototype.html` as the last step of the implementation, and keep the Brief and this record.

The flags in the prototype are simplified stand-ins, the TWINT number is a placeholder, and all data is invented. The dashboard API has to supply more than today: the Tournament phase, Jackpot and player count, the Joker quota, Games in play, the new statistics with averages, the Host counts, a pending player's would-be Ranking, and the number of group-stage Games still open for betting. The payout shares need one shared source.
