# DESIGN — TODO-AND

Status: **APPROVED v1 (APR-010, 2026-12-24)**, amended by APR-017, APR-018 and APR-019 (section 4)
Task: TASK-003 · Role: Product Designer · Version 1 · 2026-12-21
Basis: approved PRD v1 (APR-009) and the approved web design (TODO-WEB DESIGN v1), adapted to Android.
Legend: [A] approved requirement · [P] proposed design choice · [V] verified by calculation · [U] unknown

## 1. Principles [P]
Same minimalist language as the web pilot: one column, generous whitespace, one accent colour, no image assets, no decorative animation. Native Android feel through Compose Material components, but with the fixed palette below (no dynamic/wallpaper colour), so the three pilots look related.

## 2. Layout (one screen) [P]
```
+------------------------------------------+
|  To-do                      (title)      |
|                                          |
|  [ What needs doing?        ] [ Add ]    |
|                                          |
|  [ ] Buy milk                        ×   |
|  [x] Pay bill  (struck through, muted)  ×|
|  [ ] Call mum                        ×   |
|                                          |
|  2 of 3 left     (small, muted)          |
+------------------------------------------+
```
- Single scrolling list; the input row sits above it. Content respects system bars (edge-to-edge insets) and the on-screen keyboard (the input stays visible).
- Horizontal padding 16dp (24dp on width of 600dp or more). Portrait and landscape use the same single column; maximum content width 480dp, centred on wider screens.
- Empty state: muted text "Nothing to do. Add your first item above."
- "n of m left" counter is derived from the list; it adds no feature [P, same as web].
- Delete is a "×" control at the row end, content description "Delete <item text>".
- No confirmation on delete (no undo in the PRD; list is trivial) [P, same as web].
- The close glyph is drawn as the text character "×" or a core icon already part of the Compose Material core set; the large "extended icons" library is NOT used (it would be an extra dependency). Final choice in the plan.

## 3. Visual style [P]
- Font: the system default font; no bundled fonts (no network, no assets). Sizes in sp: title 24, body 16, meta 14. Scales with the system font size up to 200% without clipping; rows grow in height.
- Colours: same tokens as the web design, light and dark following the system theme, no in-app toggle.

| Token | Light | Dark |
|---|---|---|
| background | #fafafa | #141414 |
| text | #1a1a1a | #ececec |
| muted | #666666 | #a0a0a0 |
| accent | #2b6a58 | #6fc4aa |
| border | #8a8a8a (input/controls) | #7a7a7a |

- Contrast [V, carried over from the web design's computed values for the same colours]: text 16.7:1 light / 15.6:1 dark; muted 5.5:1 / 7.0:1; accent 6.1:1 / 8.9:1; control borders 3.3:1 / 4.3:1; white on accent button 6.4:1 (light), `#141414` on accent about 8.9:1 (dark). All meet WCAG AA.
- Completed item: text struck through and muted, checkbox checked. State is never conveyed by colour alone.
- Shape: small corner radius (4-8dp), no shadows beyond the system defaults of the chosen components.

## 4. Interaction [P]
- The keyboard action key ("Done") adds the item; the input is cleared and keeps focus.
- Exception (APR-017, 2026-12-24): when there is so little height that the list is left out while the keyboard is open (a landscape phone), a successful add closes the keyboard and scrolls the list to the new item. A rejected add keeps focus and the keyboard. Other layouts keep the keyboard open.
- In every layout a successful add scrolls the list to the new item (APR-018, 2026-12-24). A rejected add, loading, toggling and deleting do not scroll.
- APR-019 (2026-12-25): if the keyboard opens after an add and would hide the list (adding on a landscape phone with the keyboard closed), it is closed, once, so the new item stays visible. Dragging the list stops it from following the new item.
- Empty or whitespace-only input: nothing is added, the input keeps focus (FR-5); no dialog.
- Typing beyond 200 characters is not accepted (FR-7); the text is not silently cut after entry.
- Tapping the checkbox or the item text toggles completion (FR-2).
- Delete via "×" (FR-3); afterwards focus returns to the input, except where the keyboard would hide the list (APR-019: less than 480dp of height without the keyboard, such as a landscape phone); there focus is not moved and the keyboard does not open.
- Notices (FR-9, FR-10), muted small text under the list heading: "Saved items could not be loaded." and "Changes could not be saved."; both clear on the next successful save (same wording and rules as the approved web design).
- Rotation (NFR-4/AC-10): list and typed text are unchanged.

## 5. Accessibility [P]
- Every control has a TalkBack label; each row reads as "<text>, checkbox, checked/not checked" and exposes a "Delete" action with the item name.
- Touch targets at least 48dp x 48dp for the checkbox row, the delete control and the Add button.
- The counter and notices are announced politely (live region semantics).
- Focus order: input, Add, list rows (checkbox, delete). Visible focus indication for keyboard and switch access (system default plus 2dp accent outline where Compose does not draw one [U, check in testing]).
- Respects the system "remove animations" setting: the design uses no custom animation.

## 6. Out of scope
Theme toggle, dynamic colour, icons beyond "×", animations, editing, filters, drag-and-drop, tablet layouts (PRD out of scope).

## 7. Unknowns [U]
- Exact component choice (Material 3 vs lighter foundation components) is an architecture decision in the plan; the design must be achievable with either.
- Focus-ring behaviour for keyboard/switch access in Compose: to be checked in the manual checklist.

## 8. Decisions for the user
1. Approve reusing the web design language and fixed palette (no Material You dynamic colour), or ask for dynamic colour.
2. Approve the "n of m left" counter, or remove it.
3. Approve the unconfirmed delete, or ask for a confirm step.
4. Approve the notices' wording and clearing rules (unchanged from web), or change them.
