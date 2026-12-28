---
title: Breaks  
type: data-model  
area: timer  
area_code: BREAK  
status: draft  
version: 0.1  
owner: Remijius  
related:  
  - timer/today.md  
  - schedule/week-schedule.md  
created: 2026-12-25  
updated: 2026-12-25  
approved:  

---

# Breaks

## Purpose

A break is time inside an entry that does not count as worked. This spec says how breaks are stored, how they change the worked time everywhere in the app, and how the user adds, changes or removes one after the fact. Taking a break live, with Break and Resume, is in the Today spec.

This is a draft. The rules below follow from decisions the developer already made in `timer/today.md`. Everything else is under Open questions.

## Scope

- Storing breaks, and updating the database of existing installs.
- The worked time of an entry, a day, a week and a month when entries have breaks.
- Breaks in the entry editor: showing, adding, changing and removing them.
- Breaks on Timesheet: the entry rows, the day headers, the bars and the summary.

## Out of scope

- Break and Resume on the Today screen, and how Today shows breaks (`timer/today.md`).
- The scheduled break in the week schedule (`schedule/week-schedule.md`).
- The rest of the entry editor and of Timesheet. Each gets its own spec; until then their rules are in `docs/04-screens.md` §2 and §3.
- Breaks in the CSV export, and reminders about breaks (Milestone 2).
- Paid breaks, break types and notes on a break.

## Glossary

The terms Entry, Running entry, Entry's day, Break, Scheduled break, On break and Worked time are used as in `timer/today.md`.

| Term | Meaning |
|---|---|
| Open break | A break with no end yet. Only a running entry can have one. |
| Finished break | A break with a start and an end. |
| Break time | The total length of an entry's breaks. An open break counts up to now. |
| Entry length | The time from the entry's start to its end, or to now while running, with breaks included. |

## Entities

```mermaid
erDiagram
  ENTRY ||--o{ BREAK : has
```

### Break

A stretch of time inside one entry during which the user was not working.

| ID | Field | Type | Required | Rules | Default | Set by | Mutable |
|---|---|---|---|---|---|---|---|
| VAL-BREAK-001 | Entry | Reference to an entry | Yes | The entry must exist | None | App | No |
| VAL-BREAK-002 | Start | Moment in time | Yes | Not before the entry's start | Moment of the Break tap | User | Yes, in the entry editor |
| VAL-BREAK-003 | End | Moment in time | No; empty while open | Not before the break's start, and not after the entry's end | Moment of the Resume or Clock out tap | User | Yes, in the entry editor |

## Requirements

### Worked time

- **REQ-BREAK-001** An entry's worked time is its entry length minus its break time, and never below 0. Example: 09:00 to 17:00 with breaks of 30m and 15m gives 7h 15m.
- **REQ-BREAK-002** The worked time of a day, a week and a month leaves out break time on every screen that shows it. Today, Timesheet and the entry editor show the same worked time for the same entry.
- **REQ-BREAK-003** A break counts on its entry's day, also when the break itself is after midnight.
- **REQ-BREAK-004** The scheduled break never changes worked time (REQ-TODAY-049, `timer/today.md`).
- **REQ-BREAK-005** The 16 hour prompt (REQ-TODAY-028) uses the entry length, so breaks do not delay it.

### Entry editor

- **REQ-BREAK-006** The user can add a missed break to an entry in the entry editor.

## Relationships

| ID | From | To | Cardinality | On delete |
|---|---|---|---|---|
| REQ-BREAK-007 | Entry | Break | One entry has zero or more breaks. A break belongs to exactly one entry. | Deleting an entry hides its breaks with it. They are removed for good when the entry is. |

## Invariants

- **VAL-BREAK-004** An entry has at most one open break.
- **VAL-BREAK-005** A finished entry has no open break.

## Lifecycle

| ID | State | Entered when | Allowed next states |
|---|---|---|---|
| STATE-BREAK-001 | Open | The user taps Break (REQ-TODAY-035) | Finished |
| STATE-BREAK-002 | Finished | The user taps Resume or Clock out (REQ-TODAY-036, REQ-TODAY-037) | None |

- **REQ-BREAK-008** Undo after deleting an entry brings back its breaks as they were, an open break included.

## Storage and sync

- **REQ-BREAK-009** Breaks are stored in the app's local database, which is the only copy.

## Migration

- **REQ-BREAK-010** Updating the app keeps every stored entry and schedule unchanged. Existing entries have no breaks.
- **REQ-BREAK-011** The worked time of every entry recorded before the update stays the same after it.

## Validations

| ID | Field | Rule | When checked | Message on failure |
|---|---|---|---|---|

The checks in the entry editor are undecided; see Open questions 3 and 6.

## Error cases

| ID | Cause | What the user sees | What the system does | Recovery |
|---|---|---|---|---|
| ERR-BREAK-001 | Storage error on Break or Resume | As ERR-TODAY-004 and ERR-TODAY-005 (`timer/today.md`) | Stores nothing | Tap again |

## UI

- Design: none yet for breaks in the entry editor or on Timesheet; see Open questions 1.

## Non-functional

### Performance

- Undecided; see Open questions 11.

### Accessibility

- Undecided; it follows the design (Open questions 1).

### Security and privacy

- Not applicable, because breaks stay on the device with the entries and are never sent anywhere (ARCH-04).

### Translations and locales

- Not applicable, because the app is English only. All text comes from the app's string resources.

### Analytics and logging

- Not applicable, because the app has no analytics and no network calls (ARCH-04).

### Offline and sync

- Not applicable, because the app is local only, with no backend or sync.

## Open questions

- [ ] 1. What do breaks look like in the entry editor? Raised 2026-12-25. The old prototype's Edit entry sheet has a "Breaks" section below the times, with "Add break", one row per break (start, end, length, remove) and "No breaks" when empty. Suggested answer: use that layout with the app's own time pickers, unless the developer wants to design it first.
- [ ] 2. Does a new entry added by hand start with the scheduled break? Raised 2026-12-25. The editor fills in the day's scheduled hours, such as 09:00 to 17:00. Without a break, saving that gives 8h of 7h 30m, "30m over". Suggested answer: yes, the scheduled break is filled in at the middle of the shift, where the Schedule screen draws it. The user can change or remove it before saving, so the app still never records a break by itself (REQ-TODAY-051).
- [ ] 3. What happens to a break that no longer fits when the user changes an entry's start or end? Raised 2026-12-25. Example: 09:00 to 17:00 with a break at 16:30 to 16:45, and the end is changed to 16:00. Suggested answer: the editor shows an error on that break and Save is disabled until the user changes or removes it. Nothing is cut off silently.
- [ ] 4. How do breaks count when two entries overlap? Raised 2026-12-25. Example: entry A is 09:00 to 12:00 with a break at 10:00 to 11:00, and entry B is 10:30 to 11:30. Suggested answer: time worked in either entry counts, once. That gives 2h 30m: 09:00 to 10:00, and 10:30 to 12:00.
- [ ] 5. Is a very short break, such as an accidental tap of a few seconds, kept? Raised 2026-12-25. It would show as "1 break, 0m". Suggested answer: it is kept, and the user can remove it in the entry editor.
- [ ] 6. Can two breaks in one entry overlap? Raised 2026-12-25. Suggested answer: no, the editor shows an error and Save is disabled. One break may start at the moment another ends.
- [ ] 7. What can the user do with an open break in the entry editor? Raised 2026-12-25. Suggested answer: its end reads "On break". The user can set an end, which resumes the entry on Save, or remove the break. Setting the entry's end while the break is open ends the break at the same moment.
- [ ] 8. Does changing breaks in the editor mark the entry as "Edited by hand"? Raised 2026-12-25. Suggested answer: yes, like any other change there. Break and Resume on Today do not.
- [ ] 9. How does Timesheet show breaks? Raised 2026-12-25. Suggested answer: the entry row shows the same text as on Today, such as "Code review · 1 break, 8m" (UI-TODAY-032). The day headers, bars and summary only leave the break time out.
- [ ] 10. How is a break after midnight entered, when the pickers only set a time of day? Raised 2026-12-25. Suggested answer: the time is taken as the first such time at or after the entry's start. In an entry from 22:00 to 06:00, a break at 01:00 is on the next day.
- [ ] 11. Are there limits on the number of breaks, or on speed? Raised 2026-12-25. Suggested answer: no limit on breaks, and no speed rule.
- [ ] 12. Can the project add Room's test library, `androidx.room:room-testing`? Raised 2026-12-25. This is the database's first change, and a migration test is required (DEV-41, DEV-64). The library is not in the project, and adding one needs the developer's approval (DEV-56). Suggested answer: yes, for tests only.

## Accepted risks

- A user who takes a break and forgets to record it gets extra time they did not earn, until they add it in the entry editor. Accepted 2026-12-25 for REQ-TODAY-051 (`timer/today.md`).

## Changelog

| Version | Date | Change | IDs added / changed / removed |
|---|---|---|---|
| 0.1 | 2026-12-25 | First draft, from the decisions in `timer/today.md` | |
