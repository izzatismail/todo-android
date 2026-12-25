# USER FLOWS — TODO-AND (draft v1, with DESIGN v1)

1. **First launch:** empty state text shown; input focused or ready; counter hidden or "0 of 0 left" is NOT shown (nothing to count) [P].
2. **Add:** type text, press the keyboard action key or Add; item appears at the bottom and the list scrolls to it (APR-018); input cleared and focused; counter updates; change saved immediately. On a landscape phone the keyboard is closed instead, so the new item can be seen (APR-017), also when it was closed before the add (APR-019).
3. **Add invalid:** empty or whitespace-only: nothing happens; input stays focused.
4. **Complete / un-complete:** tap the checkbox or the text; style changes (strike-through plus checked box); saved immediately.
5. **Delete:** tap "×"; item removed at once; focus returns to the input, except on a landscape phone, where the keyboard would hide the list (APR-019); the list does not scroll; saved immediately.
6. **Relaunch / process death / reboot:** list restored exactly (AC-1..AC-3).
7. **Corrupted or unreadable storage:** app starts with an empty list; notice "Saved items could not be loaded."; no crash; the notice clears after the next successful save; the first add overwrites the corrupted data (FR-10).
8. **Save failure:** notice "Changes could not be saved."; the in-memory list keeps working; clears after the next successful save.
9. **Rotate:** list and typed text unchanged.
10. **Item text `<b>x</b>`:** shown literally (AC-5).
