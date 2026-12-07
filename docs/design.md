# Stillday design

Stillday opens directly into today’s agenda. The dark surfaces and lavender accents keep attention on the selected day, the next event, and the actions used most often.

![Stillday app icon showing a lavender crescent and star on a plum background](../app/src/main/res/drawable-nodpi/stillday_icon.png)

## Screens

| Today | Calendar |
| --- | --- |
| <img src="images/today.png" alt="Today view" width="260"> | <img src="images/calendar.png" alt="Calendar view" width="260"> |

The previews show the planner at phone width with example events.

| Screen | What it does |
| --- | --- |
| Today | Shows the selected week and the day’s events in time order. Rounded event cards show the category and completion state. |
| Calendar | Shows a month at a glance. Dots mark days with events. Selecting a day opens its agenda below. |
| All plans | Lists scheduled events grouped by date. |
| Generate schedule | Takes a task list, time window, and breaks. The preview shows the proposed times before anything is saved. |
| New event | Captures the title, date, start and end time, category, and optional notes. |

## Visual system

| Use | Color |
| --- | --- |
| App background | `#15141C` |
| Panel surface | `#1E1C28` |
| Surface borders | `#302D3E` |
| Primary text | `#F5F0FA` |
| Secondary text | `#AAA4B8` |
| Primary action | `#DBC0FA` |
| Focus events | `#C59CE9` |
| Personal events | `#9ACDC4` |
| Breaks | `#E8BA9B` |

System fonts stay readable at phone sizes. Category names appear alongside their color so events can be identified without relying on color alone. The bottom navigation keeps Today, Calendar, and All plans within reach on a phone. The artwork is rendered in CSS and the app includes its icon. Both are available offline.

Editable design files are in the [stylesheet](../planner/style.css), [interface markup](../planner/index.html), and [icon source](../planner/icon.svg).
