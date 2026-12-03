# Mind Twist — The 7 Trick Types (`TrickType`)

Every puzzle in **Mind Twist** is tagged with one of 7 `TrickType` values in `puzzles_en.json`. This tag describes *how* the puzzle tricks the player's expectations, independently from the input mechanic (`PuzzleType`).

---

## 1. `WORDPLAY`
- **Concept**: The riddle hinges on literal phrasing, double meanings, or linguistic traps rather than math or visuals.
- **Examples**:
  - *"A farmer has 17 sheep. All but 9 run away. How many are left?"* → `9` ("all but 9" means 9 stayed).
  - *"What word becomes shorter when you add two letters to it?"* → `short` (+ "er" = shorter).

## 2. `TEXT_AS_OBJECT`
- **Concept**: The question text itself is part of the playable world — words can be dragged, deleted, or used as physical tools in the scene.
- **Examples**:
  - *"Put out the fire with water"* → Drag the word **"water"** from the question onto the fire.
  - *"Delete the wrong word"* → Drag the word **"wrong"** into the trash bin.

## 3. `SENSOR`
- **Concept**: Physical device motion (accelerometer / gravity) solves the puzzle instead of touching the screen.
- **Examples**:
  - *"Get the apple down from the tree"* (`SHAKE`) → Shake the phone.
  - *"Make the sad face smile"* (`TILT_FLIP`) → Turn the phone upside down.

## 4. `MISDIRECTION`
- **Concept**: Visuals, labels, or familiar tropes intentionally steer the player toward an obvious-looking decoy.
- **Examples**:
  - *"Turn off the light"* → Tap the wall switch, not the glowing bulb.
  - *"Find 3 differences"* (`NO_ANSWER`) → The two pictures are identical; press **"No differences"**.
  - Hidden objects under rugs, cushions, or paintings (`DRAG_REVEAL`).

## 5. `MEMORY`
- **Concept**: Information disappears or changes as you interact, forcing recall of positions or sequences.
- **Examples**:
  - *"Tap the symbols in order: star, circle, triangle, square"* (`MEMORY_SEQUENCE`) → Each symbol vanishes when tapped.

## 6. `REALTIME`
- **Concept**: Time, motion, or frame-by-frame updates are active; either you react in real time or break the timer itself.
- **Examples**:
  - *"Catch 5 falling coins"* (`REALTIME_CATCH`) → Slide the basket at 60fps.
  - *"Win the race before time runs out"* (`TIMER_TRAP`) → Tap the countdown timer to freeze it, then finish the race.

## 7. `GESTURE`
- **Concept**: Multi-step physical touch interactions — dragging, merging, mixing colors, shining a light in the dark, long-pressing, or two-finger pinch/spread.
- **Examples**:
  - *"Put the elephant in the fridge"* (`DRAG_DROP`) → Open door → drag elephant in → close door.
  - *"Open the curtains"* (`TWO_FINGER`) → Spread two fingers apart.
  - *"Where is the purple balloon?"* (`COLOR_MIX`) → Drag red and blue balloons together.
