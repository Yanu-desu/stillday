# Stillday design

![Stillday cover with two phone screens](images/cover.png)

Stillday opens directly into today’s agenda. The date, upcoming events, and the button for generating a schedule are visible before scrolling on typical phone screens.

## Planning flow

1. Tap **Generate schedule** from Today.
2. Enter one task per line. Set a planning window and the gap between tasks. Use `| minutes` to give a task a specific duration.
3. Tap **Preview schedule** to see the times Stillday found around existing events. Change an input to regenerate the preview, or tap **Add to schedule** to save it.

| Today | Calendar | Schedule preview |
| --- | --- | --- |
| <img src="images/today.png" alt="Today view" width="240"> | <img src="images/calendar.png" alt="Calendar view" width="240"> | <img src="images/schedule-preview.png" alt="Schedule preview before saving" width="240"> |

The screenshots use example events at phone width.

## Screen states

| Screen | What it does |
| --- | --- |
| Today | Shows the selected week and the day’s events in time order. Rounded event cards show the category and completion state. |
| Calendar | Shows a month at a glance. Dots mark days with events. Selecting a day opens its agenda below. |
| All plans | Lists scheduled events grouped by date. |
| Generate schedule | Takes a task list, time window, and breaks. The preview shows the proposed times before anything is saved. |
| New event | Captures the title, date, start and end time, category, and optional notes. |

An empty agenda points to the actions for adding or generating a schedule. If the tasks do not fit, the generator identifies the first task it cannot place and keeps the form open. In the agenda, completed events retain their category and time, with a checked control and a struck-through title.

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

System fonts follow the device’s interface. Category names appear alongside color. The sticky bottom navigation keeps Today, Calendar, and All plans within reach on a phone. The Today artwork is rendered in CSS and shipped with the app.

## Design files

The [cover layout](social-card.html) uses the phone screenshots and the same colors as the app. Render it at 1280 × 640 when updating the cover image. The interface is defined in the [stylesheet](../planner/style.css) and [markup](../planner/index.html). The [icon source](../planner/icon.svg) provides the crescent and star artwork.
