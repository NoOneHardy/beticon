---
version: alpha
name: Beticon
colors:
  primary: "#3ddc84"
  on-primary: "#0b0b0b"
  primary-gradient-end: "#b6f36a"
  background: "#121212"
  surface: "#1a1a1a"
  surface-raised: "#222222"
  input: "#0c0c0c"
  input-border: "#6e6e6e"
  line: "#2e2e2e"
  text: "#f2f2f2"
  text-secondary: "#a6a6a6"
  owed: "#f5b941"
  failed: "#ff7a6b"
typography:
  body:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: 400
    lineHeight: 1.45
  supporting:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: 400
    lineHeight: 1.45
  heading-block:
    fontFamily: Inter
    fontSize: 17px
    fontWeight: 600
    lineHeight: 1.45
  heading-page:
    fontFamily: Inter
    fontSize: 20px
    fontWeight: 600
    lineHeight: 1.3
  figure:
    fontFamily: Inter
    fontSize: 20px
    fontWeight: 600
    lineHeight: 1.1
rounded:
  panel: 12px
  input: 10px
spacing:
  page: 16px
  block: 28px
  side-column: 340px
components:
  panel:
    backgroundColor: "{colors.surface}"
    rounded: "{rounded.panel}"
  panel-raised:
    backgroundColor: "{colors.surface-raised}"
    rounded: "{rounded.panel}"
  score-input:
    backgroundColor: "{colors.input}"
    textColor: "{colors.text}"
    typography: "{typography.figure}"
    rounded: "{rounded.input}"
    width: 52px
    height: 44px
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    rounded: "{rounded.panel}"
    height: 48px
---

## Overview

Beticon is a calm, dark tool for a betting game among friends. The first design in this style is the dashboard; its prototype, Brief and record are in `docs/design/dashboard/`.

## Colors

- The neutrals carry no colour tint: page `background`, panel `surface`, raised panel `surface-raised`, `line` for dividers and panel borders, `text` and `text-secondary`. Dark theme only.
- `primary` (green) is for links, saved, hits and the player's own row.
- The gradient from `primary` to `primary-gradient-end` appears only on the one key figure of a block, never on headings.
- `owed` (amber) means something is owed: open, incomplete, warning.
- `failed` (salmon) means failed, locked, denied or wasted.
- A status always has text beside the colour.
- `input-border` keeps input boxes at a contrast of 3:1 against panels.

## Typography

Inter throughout, with tabular figures. Two weights do the work: regular for reading, semibold for what is scanned. Body is 16 px, supporting text 13 px, block headings 17 px.

## Layout

Phone first, in one column. From 900 px there are two zones: a main column for the work and a 340 px side column that stays in view.

## Elevation & Depth

Panels are flat with a hairline border. At most one panel per screen is raised, with a soft shadow.

## Shapes

Panels have a 12 px corner radius, input boxes 10 px.

## Voice & Content Strategy

German with Swiss spelling (no ß) and the informal "du". Domain terms use the UI labels named in `GLOSSARY.md`: Tippschein, Rangliste, Joker, Punkteverteilung.

## Components

**Game row**: two Team lines, each with flag and name, and the Scoreline boxes at the right. From 1200 px it becomes one line with the boxes between the flags. Flags are the main source of colour.

## Unique Idea

**Points strip**: four segments in the ratio 5 : 2 : 2 : 1 (winner or tie, home goals, guest goals, total goals) that light up in `primary` for what a Bet got right. It is used wherever a Bet's Points are shown next to its Result.
