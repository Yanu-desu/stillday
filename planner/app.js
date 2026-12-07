'use strict';

const storageKey = 'stillday.events.v1';
const deviceStorage = globalThis.StilldayStorage;
const categories = {
  work: { label: 'Focus', icon: 'briefcase' },
  personal: { label: 'Personal', icon: 'leaf' },
  rest: { label: 'Break', icon: 'cup' },
};
const weekdays = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
const content = document.querySelector('#content');
const eventDialog = document.querySelector('#event-dialog');
const eventForm = document.querySelector('#event-form');
const planDialog = document.querySelector('#plan-dialog');
const planForm = document.querySelector('#plan-form');
const preview = document.querySelector('#plan-preview');
const planSubmit = document.querySelector('#plan-submit');
const toast = document.querySelector('#toast');
const dateText = (date, options) => new Intl.DateTimeFormat('en', options).format(date);
const escapeHtml = value => String(value).replace(/[&<>"']/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
const pad = value => String(value).padStart(2, '0');
const dayKey = date => `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
const fromKey = key => new Date(`${key}T12:00:00`);
const todayKey = () => dayKey(new Date());
const icon = name => `<svg aria-hidden="true"><use href="#${name}"/></svg>`;
const minutes = time => Number(time.slice(0, 2)) * 60 + Number(time.slice(3, 5));
const timeValue = total => `${pad(Math.floor(total / 60))}:${pad(total % 60)}`;
const monthStart = date => new Date(date.getFullYear(), date.getMonth(), 1, 12);
const uid = () => globalThis.crypto?.randomUUID?.() ?? `${Date.now()}-${Math.random().toString(36).slice(2)}`;

let selected = todayKey();
let visibleMonth = monthStart(fromKey(selected));
let view = 'today';
let editing = null;
let planned = null;
let toastTimer;
let events = loadEvents();

function addDays(date, count) {
  const result = new Date(date);
  result.setDate(date.getDate() + count);
  return result;
}

function monday(date) {
  return addDays(date, -((date.getDay() + 6) % 7));
}

function loadEvents() {
  try {
    const saved = deviceStorage ? deviceStorage.read() : localStorage.getItem(storageKey);
    if (saved !== null) return JSON.parse(saved);
  } catch { /* Start with the example schedule if the stored data is unavailable. */ }
  return [
    ['Morning reset', '08:30', '09:00', 'personal'],
    ['Deep work', '09:30', '11:00', 'work'],
    ['Lunch break', '12:00', '12:45', 'rest'],
    ['Weekly planning', '14:00', '14:45', 'work'],
  ].map(([title, start, end, category], index) => ({
    id: `example-${index}`, title, start, end, category, date: selected, notes: '', done: false, example: true,
  }));
}

function saveEvents(next) {
  try {
    const serialized = JSON.stringify(next);
    if (deviceStorage) {
      if (!deviceStorage.write(serialized)) throw new Error('Device storage write failed');
    } else {
      localStorage.setItem(storageKey, serialized);
    }
    events = next;
    return true;
  } catch {
    notify('Stillday could not save on this device.');
    return false;
  }
}

function notify(message) {
  clearTimeout(toastTimer);
  toast.textContent = message;
  toast.classList.add('visible');
  toastTimer = setTimeout(() => toast.classList.remove('visible'), 3200);
}

function eventsFor(key) {
  return events.filter(event => event.date === key).sort((left, right) => left.start.localeCompare(right.start));
}

function timeDisplay(time) {
  const total = minutes(time);
  const hour = Math.floor(total / 60);
  return `${hour % 12 || 12}:${pad(total % 60)} ${hour < 12 ? 'AM' : 'PM'}`;
}

function dayButton(date, month) {
  const key = dayKey(date);
  const weekday = dateText(date, { weekday: 'short' });
  const outside = month && date.getMonth() !== visibleMonth.getMonth();
  const dayContent = month ? date.getDate() : `<span>${weekday}</span><strong>${date.getDate()}</strong>`;
  const hasPlans = events.some(event => event.date === key);
  return `<button type="button" class="${month ? 'month-day' : 'week-day'}${outside ? ' outside' : ''}" data-date="${key}" aria-label="${dateText(date, { dateStyle: 'full' })}${hasPlans ? ', has events' : ''}" aria-pressed="${selected === key}"${key === todayKey() ? ' aria-current="date"' : ''}>${dayContent}<i class="day-dot${hasPlans ? '' : ' blank'}" aria-hidden="true"></i></button>`;
}

function stepButtons(type) {
  return `<div class="arrows"><button type="button" class="icon-button" data-${type}="-1" aria-label="Previous ${type}">${icon('left')}</button><button type="button" class="icon-button" data-${type}="1" aria-label="Next ${type}">${icon('right')}</button></div>`;
}

function monthCalendar(large = false) {
  const start = monday(visibleMonth);
  const month = dateText(visibleMonth, { month: 'long', year: 'numeric' });
  const dates = Array.from({ length: 42 }, (_, offset) => dayButton(addDays(start, offset), true)).join('');
  return `<section class="panel ${large ? 'calendar-large' : ''}" aria-label="Monthly calendar"><div class="panel-head"><h2>${large ? month : 'Calendar'}</h2>${stepButtons('month')}</div>${large ? '' : `<p class="month-label">${month}</p>`}<div class="month-grid">${weekdays.map(day => `<span class="month-weekday">${day}</span>`).join('')}${dates}</div></section>`;
}

function weekCalendar(date) {
  const start = monday(date);
  const days = Array.from({ length: 7 }, (_, offset) => dayButton(addDays(start, offset), false)).join('');
  return `<section class="week" aria-label="Schedule week"><div class="week-head"><strong>${dateText(date, { month: 'long', year: 'numeric' })}</strong>${stepButtons('week')}</div><div class="week-grid">${days}</div></section>`;
}

function timeline(items) {
  if (!items.length) return '<div class="empty"><strong>No events planned</strong><p>Add an event or generate a schedule for this day.</p></div>';
  return `<div class="timeline">${items.map(event => {
    const category = categories[event.category];
    const title = escapeHtml(event.title);
    const id = escapeHtml(event.id);
    return `<article class="event${event.done ? ' completed' : ''}"><div class="times"><strong>${timeDisplay(event.start)}</strong><span>${timeDisplay(event.end)}</span></div><div class="event-card ${event.category}"><button type="button" class="event-main" data-edit="${id}" aria-label="Edit ${title}"><span class="category-icon">${icon(category.icon)}</span><span class="event-text"><strong>${title}</strong><small>${category.label}</small></span></button><button type="button" class="icon-button done" data-done="${id}" aria-label="Mark ${title} complete" aria-pressed="${event.done}"><span>${icon('check')}</span></button></div></article>`;
  }).join('')}</div>`;
}

function agenda(items, date) {
  return `<section aria-labelledby="agenda-heading"><div class="section-head"><div><h2 id="agenda-heading">${selected === todayKey() ? 'Today’s schedule' : 'Daily schedule'}</h2><p>${dateText(date, { weekday: 'long', month: 'long', day: 'numeric' })} · ${items.length} ${items.length === 1 ? 'event' : 'events'}</p></div><button type="button" class="text-button" data-add>${icon('plus')} Add event</button></div>${timeline(items)}</section>`;
}

function overview(items) {
  const done = items.filter(event => event.done).length;
  const percent = items.length ? (done / items.length) * 100 : 0;
  const scheduled = items.reduce((sum, event) => sum + minutes(event.end) - minutes(event.start), 0);
  const duration = [Math.floor(scheduled / 60) && `${Math.floor(scheduled / 60)}h`, scheduled % 60 && `${scheduled % 60}m`].filter(Boolean).join(' ') || '0m';
  return `<section class="panel overview" aria-labelledby="overview-heading"><div class="panel-head"><h2 id="overview-heading">Day overview</h2></div><div class="overview-top"><span class="category-icon">${icon('clock')}</span><div><strong>${duration} planned</strong><p>${items.length} ${items.length === 1 ? 'event' : 'events'} scheduled</p></div></div><div class="progress" role="progressbar" aria-label="Events completed" aria-valuenow="${Math.round(percent)}"><span style="width:${percent}%"></span></div><p class="progress-note">${done} of ${items.length} completed</p></section>`;
}

function hero(date) {
  return `<section class="hero" aria-labelledby="welcome"><div class="orbit-art" aria-hidden="true"><i class="ring back"></i><i class="ring"></i><i class="planet"></i><i class="ring front"></i><i class="star one"></i><i class="star two"></i><i class="star three"></i></div><div class="hero-copy"><p class="hero-date">${dateText(date, { weekday: 'long', month: 'long', day: 'numeric' })}</p><h1 id="welcome">${selected === todayKey() ? 'Plan your day' : 'Plan ahead'}</h1><p class="hero-description">Turn your tasks into a daily schedule.</p><button type="button" class="button primary" data-plan>${icon('spark')} Generate schedule</button></div></section>`;
}

function allPlans() {
  const dates = [...new Set(events.map(event => event.date))].sort();
  return dates.length ? dates.map(key => `<section class="plan-group"><h2>${dateText(fromKey(key), { dateStyle: 'full' })}</h2>${timeline(eventsFor(key))}</section>`).join('') : timeline([]);
}

function render() {
  const date = fromKey(selected);
  const items = eventsFor(selected);
  document.querySelectorAll('[data-view]').forEach(button => {
    if (button.dataset.view === view) button.setAttribute('aria-current', 'page');
    else button.removeAttribute('aria-current');
  });
  const sample = events.some(event => event.example) ? '<button class="sample" type="button" data-clear-sample>Remove example events</button>' : '';
  if (view === 'calendar') {
    content.innerHTML = `<header class="page-heading"><h1>Calendar</h1><p>Select a date to see what’s planned.</p></header><div class="dashboard"><div class="main-column">${monthCalendar(true)}${agenda(items, date)}</div><div class="side-column">${overview(items)}${sample}</div></div>`;
  } else if (view === 'plans') {
    content.innerHTML = `<header class="page-heading"><h1>All plans</h1><p>Your scheduled events, organized by date.</p></header><div class="dashboard"><div class="plans-list">${allPlans()}</div><div class="side-column"><button type="button" class="button primary" data-plan>${icon('spark')} Generate schedule</button>${sample}</div></div>`;
  } else {
    content.innerHTML = `<div class="dashboard"><div class="main-column">${hero(date)}${weekCalendar(date)}${agenda(items, date)}</div><aside class="side-column" aria-label="Calendar and day overview">${monthCalendar()}${overview(items)}${sample}</aside></div>`;
  }
}

function route() {
  const hash = location.hash.slice(1);
  view = hash === 'calendar' || hash === 'plans' ? hash : 'today';
  if (view === 'today') selectDate(todayKey());
  render();
}

function selectDate(key) {
  selected = key;
  visibleMonth = monthStart(fromKey(key));
}

function showError(form, message = '') {
  form.querySelector('.form-error').textContent = message;
}

function openEvent(event = null) {
  editing = event;
  eventForm.reset();
  showError(eventForm);
  document.querySelector('#event-heading').textContent = event ? 'Edit event' : 'New event';
  eventForm.querySelector('[data-delete]').hidden = !event;
  const defaults = { title: '', date: selected, start: '09:00', end: '10:00', category: 'work', notes: '' };
  for (const field of Object.keys(defaults)) eventForm.elements[field].value = event?.[field] ?? defaults[field];
  eventDialog.showModal();
}

function resetPreview() {
  planned = null;
  preview.hidden = true;
  preview.replaceChildren();
  planSubmit.textContent = 'Preview schedule';
  showError(planForm);
}

function openPlanner() {
  planForm.reset();
  planForm.elements.date.value = selected;
  resetPreview();
  planDialog.showModal();
}

function buildPlan({ tasks, date, start, end, gap }, occupied) {
  const lines = tasks.split(/\r?\n/).map(line => line.trim()).filter(Boolean);
  if (!lines.length) throw new Error('Enter at least one task.');
  if (lines.length > 40) throw new Error('Enter up to 40 tasks for one day.');
  const limit = minutes(end);
  let cursor = minutes(start);
  if (cursor >= limit) throw new Error('The planning window must end after it starts.');
  return lines.map(line => {
    const separator = line.lastIndexOf('|');
    const title = (separator < 0 ? line : line.slice(0, separator)).trim();
    const duration = separator < 0 ? 30 : Number(line.slice(separator + 1).trim());
    if (!title || title.length > 100 || !Number.isInteger(duration) || duration < 1 || duration > 720) {
      throw new Error('Give each task a title up to 100 characters and a duration from 1 to 720 minutes.');
    }
    for (const event of occupied) {
      if (cursor >= minutes(event.end) || cursor + duration <= minutes(event.start)) continue;
      cursor = minutes(event.end);
    }
    const finish = cursor + duration;
    if (finish > limit) throw new Error(`“${title}” does not fit. Extend the planning window or shorten your tasks.`);
    const event = { id: uid(), date, title, start: timeValue(cursor), end: timeValue(finish), category: 'work', notes: '', done: false };
    cursor = finish + Number(gap);
    return event;
  });
}

eventForm.addEventListener('submit', event => {
  event.preventDefault();
  const data = Object.fromEntries(new FormData(eventForm));
  data.title = data.title.trim();
  data.notes = data.notes.trim();
  if (!data.title) return showError(eventForm, 'Enter an event title.');
  if (data.start >= data.end) return showError(eventForm, 'The event must end after it starts.');
  const updated = { id: editing?.id ?? uid(), done: editing?.done ?? false, ...data };
  const next = [...events.filter(item => item.id !== updated.id), updated];
  if (!saveEvents(next)) return showError(eventForm, 'This event could not be saved on the device.');
  selectDate(updated.date);
  eventDialog.close();
  render();
  notify(editing ? 'Event updated' : 'Event added');
});

planForm.addEventListener('input', resetPreview);
planForm.addEventListener('submit', event => {
  event.preventDefault();
  showError(planForm);
  const data = Object.fromEntries(new FormData(planForm));
  if (planned) {
    if (!saveEvents([...events, ...planned])) return showError(planForm, 'This schedule could not be saved on the device.');
    selectDate(data.date);
    planDialog.close();
    render();
    notify(`${planned.length} ${planned.length === 1 ? 'event' : 'events'} added to your schedule`);
    return;
  }
  try {
    planned = buildPlan(data, eventsFor(data.date));
  } catch (error) {
    return showError(planForm, error.message);
  }
  preview.innerHTML = `<h3>Schedule preview</h3><ul class="preview-list">${planned.map(item => `<li><span>${escapeHtml(item.title)}</span><time>${timeDisplay(item.start)} – ${timeDisplay(item.end)}</time></li>`).join('')}</ul>`;
  preview.hidden = false;
  planSubmit.textContent = 'Add to schedule';
  planSubmit.scrollIntoView({ block: 'nearest' });
});

document.addEventListener('click', event => {
  const control = event.target.closest('button');
  if (!control) return;
  const data = control.dataset;
  if (data.view) {
    if (location.hash !== `#${data.view}`) location.hash = data.view;
    else route();
    return;
  }
  if ('close' in data) return control.closest('dialog').close();
  if ('add' in data) return openEvent();
  if ('plan' in data) return openPlanner();
  if (data.edit) return openEvent(events.find(item => item.id === data.edit));
  if ('delete' in data) {
    if (editing && saveEvents(events.filter(item => item.id !== editing.id))) {
      eventDialog.close();
      render();
      notify('Event deleted');
    }
    return;
  }
  if ('clearSample' in data && saveEvents(events.filter(item => !item.example))) {
    render();
    return notify('Example events removed');
  }
  if (data.date) selectDate(data.date);
  else if (data.week) selectDate(dayKey(addDays(fromKey(selected), Number(data.week) * 7)));
  else if (data.month) visibleMonth = new Date(visibleMonth.getFullYear(), visibleMonth.getMonth() + Number(data.month), 1, 12);
  else if (data.done) {
    if (!saveEvents(events.map(item => item.id === data.done ? { ...item, done: !item.done } : item))) return;
  } else return;
  render();
  const focusKey = ['date', 'week', 'month', 'done'].find(key => key in data);
  const refreshed = content.querySelector(`[data-${focusKey}="${CSS.escape(data[focusKey])}"]`);
  refreshed?.focus({ preventScroll: true });
  if (focusKey === 'done' && refreshed?.getAttribute('aria-pressed') === 'true') refreshed.classList.add('completion-enter');
});

window.addEventListener('hashchange', route);
window.addEventListener('storage', event => {
  if (event.key !== storageKey) return;
  events = loadEvents();
  resetPreview();
  render();
});
route();
