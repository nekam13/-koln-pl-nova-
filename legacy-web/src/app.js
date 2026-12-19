import { attachExams, createDemoState, currentAttendance, currentExams, currentGrades, getScheduleForDate, gradeValues, isValidBackup, normalizeState, periodIdFor, subjectColor, weightedAverage } from './model.js';

const main = document.querySelector('#app-main');
const dialog = document.querySelector('#dialog');
const dialogContent = document.querySelector('#dialog-content');
const dialogForm = document.querySelector('#dialog-form');
const toastElement = document.querySelector('#toast');
const weekdayNames = ['Po', 'Út', 'St', 'Čt', 'Pá', 'So', 'Ne'];
let state;
let screen = 'schedule';
let selectedDate = dateISO(new Date());
let weekStart = mondayOf(parseDate(selectedDate));
let showHolidaySchedule = false;
let toastTimer;
let dragSource = null;
let pointerStart = null;
let movedByPointer = false;
let notificationTimer;
let watchedFile = null;
let watchedFileTimestamp = 0;
let fileWatchTimer;
let syncConflict = false;
let pairCode = '';

function dateISO(date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
}

function parseDate(value) {
  return new Date(`${value}T12:00:00`);
}

function mondayOf(date) {
  const result = new Date(date);
  const weekday = (result.getDay() + 6) % 7;
  result.setDate(result.getDate() - weekday);
  return result;
}

function addDays(date, amount) {
  const result = new Date(date);
  result.setDate(result.getDate() + amount);
  return result;
}

function escapeHtml(value = '') {
  return String(value).replace(/[&<>"']/g, (character) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  })[character]);
}

function subjectFor(subjectId) {
  return state.subjects.find((subject) => subject.id === subjectId) ?? { id: '', name: 'Neznámý předmět', abbr: '?' };
}

const regionNames = {
  PHA: 'Praha', STC: 'Středočeský kraj', JHC: 'Jihočeský kraj', PLK: 'Plzeňský kraj',
  KVK: 'Karlovarský kraj', ULK: 'Ústecký kraj', LBK: 'Liberecký kraj', HKK: 'Královéhradecký kraj',
  PAK: 'Pardubický kraj', VYS: 'Kraj Vysočina', JHM: 'Jihomoravský kraj', OLK: 'Olomoucký kraj',
  ZLK: 'Zlínský kraj', MSK: 'Moravskoslezský kraj',
};

function regionLabel(id) {
  return regionNames[id] ?? (id || 'Bez oblasti');
}

function save() {
  state.updatedAt = new Date().toISOString();
  try {
    localStorage.setItem('skolnicek-backup', JSON.stringify(state));
  } catch {
    showToast('Místní úložiště není dostupné.');
  }
  if ('indexedDB' in window) {
    const request = indexedDB.open('skolnicek', 1);
    request.onupgradeneeded = () => request.result.createObjectStore('stav');
    request.onsuccess = () => {
      const database = request.result;
      const transaction = database.transaction('stav', 'readwrite');
      transaction.objectStore('stav').put(state, 'hlavni');
      transaction.oncomplete = () => database.close();
    };
  }
}

async function load() {
  let restored = null;
  if ('indexedDB' in window) {
    try {
      restored = await new Promise((resolve) => {
        const request = indexedDB.open('skolnicek', 1);
        request.onupgradeneeded = () => request.result.createObjectStore('stav');
        request.onerror = () => resolve(null);
        request.onsuccess = () => {
          const database = request.result;
          const getRequest = database.transaction('stav').objectStore('stav').get('hlavni');
          getRequest.onsuccess = () => resolve(getRequest.result ?? null);
          getRequest.onerror = () => resolve(null);
          getRequest.addEventListener('loadend', () => database.close(), { once: true });
        };
      });
    } catch {
      restored = null;
    }
  }
  if (!isValidBackup(restored)) {
    try {
      const fallback = JSON.parse(localStorage.getItem('skolnicek-backup') ?? 'null');
      restored = isValidBackup(fallback) ? fallback : null;
    } catch {
      restored = null;
    }
  }
  state = normalizeState(restored ?? createDemoState());
  save();
}

function showToast(message) {
  toastElement.textContent = message;
  toastElement.classList.add('visible');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastElement.classList.remove('visible'), 2800);
}

function renderCalendar() {
  const dates = Array.from({ length: 7 }, (_, index) => addDays(weekStart, index));
  const monthTitle = new Intl.DateTimeFormat('cs-CZ', { month: 'long' }).format(dates[3]);
  return `
    <section class="calendar-card" aria-label="Výběr dne">
      <div class="calendar-head">
        <div class="month-label">${escapeHtml(monthTitle)}</div>
        <div class="calendar-controls">
          <button class="round-button" type="button" data-action="week-prev" aria-label="Předchozí týden">‹</button>
          <button class="text-button" type="button" data-action="today">Dnes</button>
          <button class="round-button" type="button" data-action="week-next" aria-label="Další týden">›</button>
        </div>
      </div>
      <div class="week-days">
        ${dates.map((date, index) => {
          const iso = dateISO(date);
          const today = iso === dateISO(new Date());
          return `<button class="day-button ${index > 4 ? 'weekend' : ''} ${today ? 'today' : ''} ${iso === selectedDate ? 'selected' : ''}" type="button" data-action="select-date" data-date="${escapeHtml(iso)}" data-drop-date="${escapeHtml(iso)}">
            <span class="day-name">${weekdayNames[index]}</span><span class="day-number">${date.getDate()}</span>
          </button>`;
        }).join('')}
      </div>
    </section>`;
}

function lessonGroups(lessons) {
  const groups = [];
  for (let index = 0; index < lessons.length; index += 1) {
    const first = lessons[index];
    const second = lessons[index + 1];
    const combines = second && first.slot + 1 === second.slot &&
      first.subjectId === second.subjectId && first.teacher === second.teacher &&
      first.room === second.room && first.end <= second.start;
    if (combines) {
      groups.push({ ...first, combinedIds: [first.sourceId, second.sourceId], end: second.end, combined: true });
      index += 1;
    } else {
      groups.push({ ...first, combinedIds: [first.sourceId] });
    }
  }
  return groups;
}

function slotLabel(slot) {
  return slot === 0 ? 'H0 · nultá hodina' : `Hodina ${slot}`;
}

function renderLesson(lesson) {
  const subject = subjectFor(lesson.subjectId);
  const colors = subjectColor(subject.name);
  const attached = currentExams(state).filter((exam) => exam.date === selectedDate && !exam.gradeId &&
    (exam.lessonId === lesson.sourceId || (!exam.lessonId && exam.subjectId === lesson.subjectId)));
  const hourLabel = lesson.combined
    ? (lesson.slot === 0 ? 'H0–H1' : `Hodiny ${lesson.slot}–${lesson.slot + 1}`)
    : slotLabel(lesson.slot);
  return `<article class="lesson-card ${lesson.dropped ? 'dropped' : ''}" tabindex="0" role="button" aria-label="${escapeHtml(subject.name)}, ${escapeHtml(lesson.start)}" data-lesson="${escapeHtml(lesson.sourceId)}" data-drag-type="lesson" data-drag-id="${escapeHtml(lesson.sourceId)}" data-drop-lesson="${escapeHtml(lesson.sourceId)}" data-drop-date="${escapeHtml(selectedDate)}">
    <div class="lesson-time"><span>${escapeHtml(lesson.start)}</span><span>${escapeHtml(lesson.end)}</span></div>
    <div class="lesson-main">
      <span class="subject-mark" style="background:${colors.background};color:${colors.foreground}">${escapeHtml(subject.abbr)}</span>
      <span class="lesson-copy"><strong>${escapeHtml(subject.name)}${lesson.combined ? ' · dvojhodinovka' : ''}</strong><small>${escapeHtml(lesson.teacher || 'Učitel není zadán')} · ${escapeHtml(hourLabel)}</small></span>
    </div>
    <div class="lesson-meta">${lesson.dropped ? '<span class="tag">Odpadá</span>' : ''}${lesson.changed ? '<span class="tag">Změna</span>' : ''}${lesson.note ? '<span class="tag green">Praktikum</span>' : ''}<span class="room">${escapeHtml(lesson.room || 'Bez místnosti')}</span></div>
    ${!lesson.dropped ? attached.map((exam) => `<div class="lesson-exam"><span>${escapeHtml(exam.title)}</span></div>`).join('') : ''}
  </article>`;
}

function renderActivity(activity) {
  const colors = subjectColor(activity.name);
  return `<article class="activity-card">
    <span class="subject-mark" style="background:${colors.background};color:${colors.foreground}">${escapeHtml(activity.name.slice(0, 2).toUpperCase())}</span>
    <span class="lesson-copy"><strong>${escapeHtml(activity.name)}</strong><small>${escapeHtml(activity.start)}–${escapeHtml(activity.end)}${activity.place ? ` · ${escapeHtml(activity.place)}` : ''}</small></span>
    <span class="tag">Kroužek</span>
  </article>`;
}

function renderPrintWeek() {
  const dates = Array.from({ length: 5 }, (_, index) => addDays(weekStart, index));
  const schedules = dates.map((date) => getScheduleForDate(state, dateISO(date)));
  const groupsByDay = schedules.map((schedule) => lessonGroups(schedule.lessons));
  const allGroups = groupsByDay.flat();
  const title = `<h2>Rozvrh · ${escapeHtml(state.settings.schoolYear)} · ${escapeHtml(new Intl.DateTimeFormat('cs-CZ', { day: 'numeric', month: 'long', year: 'numeric' }).format(weekStart))}</h2>`;
  if (!allGroups.length) return `<section class="print-week">${title}<p class="muted">Tento týden nemá žádné vyučovací hodiny.</p></section>`;
  const minSlot = Math.min(...allGroups.map((group) => group.slot));
  const maxSlot = Math.max(...allGroups.map((group) => group.slot + (group.combined ? 1 : 0)));
  const slots = Array.from({ length: maxSlot - minSlot + 1 }, (_, index) => minSlot + index);
  const head = `<div class="print-row print-head"><span>Čas</span>${dates.map((date, index) => `<span>${weekdayNames[index]} ${date.getDate()}. ${date.getMonth() + 1}.</span>`).join('')}</div>`;
  const rows = slots.map((slot, rowIndex) => {
    const cells = dates.map((_, dayIndex) => {
      const schedule = schedules[dayIndex];
      const groups = groupsByDay[dayIndex];
      if (schedule.holiday) {
        return `<div class="print-cell">${rowIndex === 0 ? `<span class="print-holiday">Volno · ${escapeHtml(schedule.holiday.name)}</span>` : ''}</div>`;
      }
      const group = groups.find((item) => item.slot === slot);
      if (!group) return '<div class="print-cell"></div>';
      const subject = subjectFor(group.subjectId);
      const colors = subjectColor(subject.name);
      return `<div class="print-cell"><div class="print-lesson" style="background:${colors.background};color:${colors.foreground}">
        <strong>${escapeHtml(subject.abbr)} · ${escapeHtml(subject.name)}</strong>
        <small>${escapeHtml(group.start)}–${escapeHtml(group.end)}${group.teacher ? ` · ${escapeHtml(group.teacher)}` : ''}${group.room ? ` · ${escapeHtml(group.room)}` : ''}</small>
        ${group.dropped ? '<small>Odpadá</small>' : group.changed ? '<small>Suplování</small>' : ''}
      </div></div>`;
    }).join('');
    return `<div class="print-row"><span class="print-time">${slot === 0 ? 'H0' : `H${slot}`}</span>${cells}</div>`;
  }).join('');
  return `<section class="print-week">${title}<div class="print-grid">${head}${rows}</div><p class="print-note">H0 = nultá hodina · suplování a odpadlé hodiny jsou označené přímo v buňce.</p></section>`;
}

function renderSchedule() {
  const weekday = parseDate(selectedDate).getDay();
  const isSchoolDay = weekday !== 0 && weekday !== 6;
  const actual = getScheduleForDate(state, selectedDate);
  const showingNormal = showHolidaySchedule && actual.holiday;
  const lessons = showingNormal ? state.schedule.filter((lesson) => lesson.weekday === (weekday || 7)) : actual.lessons;
  const examsToday = currentExams(state).filter((exam) => exam.date === selectedDate && !exam.gradeId);
  const activities = state.activities.filter((activity) => activity.date ? activity.date === selectedDate : activity.weekday === (weekday || 7));
  let content = '';
  if (actual.holiday && !showingNormal) {
    content = `<section class="holiday-card">
      <span class="tag">Volno · ${escapeHtml(actual.holiday.from)} – ${escapeHtml(actual.holiday.to)}</span>
      <h2>${escapeHtml(actual.holiday.name)}</h2>
      <p>Pro tento den nejsou naplánované žádné vyučovací hodiny.</p>
      <button class="secondary-button" type="button" data-action="show-normal">Zobrazit běžný rozvrh</button>
    </section>`;
  } else if (lessons.length) {
    content = `<div class="lesson-list">${lessonGroups(lessons).map(renderLesson).join('')}</div>
      ${showingNormal ? '<p class="muted">Běžný rozvrh · pro tento den platí volno.</p>' : ''}`;
  } else {
    content = `<div class="empty-state"><h3>${isSchoolDay ? 'Žádné hodiny v rozvrhu' : 'Víkendový klid'}</h3>
      <p>${isSchoolDay ? 'Přidej si mimořádnou hodinu, nebo uprav svůj výchozí rozvrh.' : 'Na víkend nemáš naplánované vyučování.'}</p>
      ${isSchoolDay ? '<button class="secondary-button" data-action="add-lesson" type="button">Přidat mimořádnou hodinu</button>' : ''}</div>`;
  }
  return `<div class="page-heading"><div><div class="eyebrow">${escapeHtml(new Intl.DateTimeFormat('cs-CZ', { weekday: 'long' }).format(parseDate(selectedDate)))} · ${escapeHtml(new Intl.DateTimeFormat('cs-CZ', { day: 'numeric', month: 'long' }).format(parseDate(selectedDate)))}</div><h1>Tvůj rozvrh</h1><p class="page-description">Všechny dnešní plány na jednom místě.</p></div><div class="button-row"><button class="secondary-button" type="button" data-action="print-week">Tisk týdne</button><button class="action-button" type="button" data-action="add-lesson">+ Přidat hodinu</button></div></div>
    ${renderCalendar()}
    <div class="section-heading"><h2>${actual.holiday && !showingNormal ? 'Dnešní plán' : 'Vyučování'}</h2><span class="muted">${lessons.length ? `${lessons.length} ${lessons.length === 1 ? 'hodina' : 'hodin'}` : ''}</span></div>
    ${content}
    ${activities.length ? `<div class="section-heading"><h2>Mimoškolní aktivity</h2><span class="muted">${activities.length}</span></div><div class="activity-list">${activities.map(renderActivity).join('')}</div>` : ''}
    ${examsToday.length ? `<div class="section-heading"><h2>Písemky v tento den</h2></div><div class="exam-list">${examsToday.map((exam) => renderExam(exam)).join('')}</div>` : ''}
    ${renderPrintWeek()}`;
}

function formattedDate(date) {
  return new Intl.DateTimeFormat('cs-CZ', { day: 'numeric', month: 'long', year: 'numeric' }).format(parseDate(date));
}

function renderExam(exam) {
  const date = parseDate(exam.date);
  const subject = subjectFor(exam.subjectId);
  const lesson = attachExams(state, exam.date).find((item) => item.id === exam.id)?.lesson;
  return `<article class="exam-card" data-drag-type="exam" data-drag-id="${escapeHtml(exam.id)}" data-drop-date="${escapeHtml(exam.date)}" ${lesson ? `data-drop-lesson="${escapeHtml(lesson.sourceId ?? lesson.id)}"` : ''}>
    <div class="exam-date"><strong>${date.getDate()}</strong><small>${escapeHtml(new Intl.DateTimeFormat('cs-CZ', { month: 'short' }).format(date))}</small></div>
    <div class="exam-details"><strong>${escapeHtml(exam.title)}</strong><small>${escapeHtml(subject.name)} · ${escapeHtml(formattedDate(exam.date))}</small>
      ${lesson ? `<small>Navázáno na ${escapeHtml(lesson.start)} · ${escapeHtml(lesson.room || 'bez místnosti')}</small>` : '<small class="warning">Předmět ten den nemá hodinu · lze přesunout přetažením</small>'}</div>
    <div class="exam-actions"><button class="text-button compact" type="button" data-action="edit-exam" data-id="${escapeHtml(exam.id)}" data-no-drag>Upravit</button><button class="text-button compact" type="button" data-action="finish-exam" data-id="${escapeHtml(exam.id)}" data-no-drag>Známka</button></div>
  </article>`;
}

function renderExams() {
  const exams = currentExams(state).filter((exam) => !exam.gradeId).sort((a, b) => a.date.localeCompare(b.date));
  const archived = state.exams.filter((exam) => exam.gradeId).sort((a, b) => b.date.localeCompare(a.date));
  return `<div class="page-heading"><div><div class="eyebrow">Plánování bez stresu</div><h1>Písemky</h1><p class="page-description">Připrav se včas. Písemku můžeš přetáhnout na jiný den nebo hodinu.</p></div><button class="action-button" type="button" data-action="add-exam">+ Přidat písemku</button></div>
    <div class="grid"><section class="panel"><div class="panel-heading"><h2>Čeká tě</h2><span class="tag">${exams.length}</span></div><div class="divider"></div>
      ${exams.length ? `<div class="exam-list">${exams.map(renderExam).join('')}</div>` : `<div class="empty-state"><h3>Žádné naplánované písemky</h3><p>Volný prostor na nové výzvy.</p><button class="secondary-button" type="button" data-action="add-exam">Naplánovat písemku</button></div>`}
    </section><section class="panel"><div class="panel-heading"><h2>Dokončené</h2><span class="tag green">${archived.length}</span></div><div class="divider"></div>
      ${archived.length ? `<div class="exam-list">${archived.map((exam) => `<article class="exam-card"><div class="exam-date"><strong>OK</strong><small>Hotovo</small></div><div class="exam-details"><strong>${escapeHtml(exam.title)}</strong><small>${escapeHtml(subjectFor(exam.subjectId).name)} · Známka připsána${exam.periodId ? ` · ${escapeHtml(exam.periodId)}` : ''}</small></div></article>`).join('')}</div>` : '<p class="muted">Po dopsání písemky ji uzavři výslednou známkou.</p>'}
    </section></div>`;
}

function renderGrades() {
  const grades = currentGrades(state);
  const attendance = currentAttendance(state);
  const overall = weightedAverage(grades);
  const subjectCards = state.subjects.map((subject) => {
    const subjectGrades = grades.filter((grade) => grade.subjectId === subject.id).sort((a, b) => b.date.localeCompare(a.date));
    const average = weightedAverage(subjectGrades);
    const colors = subjectColor(subject.name);
    return `<article class="subject-card"><div class="subject-card-head"><span class="subject-mark" style="background:${colors.background};color:${colors.foreground}">${escapeHtml(subject.abbr)}</span><h3>${escapeHtml(subject.name)}</h3></div>
      <div class="average">${average === null ? '—' : average.toFixed(2).replace('.', ',')} <small>${average === null ? 'zatím bez průměru' : 'vážený průměr'}</small></div>
      <div class="grade-list">${subjectGrades.length ? subjectGrades.map((grade) => `<div class="grade-row"><span class="grade-value">${escapeHtml(grade.value)}${grade.star ? '<span class="grade-star">*</span>' : ''}</span><span class="muted">${escapeHtml(grade.date ? formattedDate(grade.date) : '')}</span><span class="tag">váha ${escapeHtml(grade.weight)}</span></div>`).join('') : '<p class="muted">Zatím tu nejsou žádné známky.</p>'}</div>
      <div class="button-row" style="margin-top:13px"><button class="secondary-button compact" type="button" data-action="add-grade" data-subject="${escapeHtml(subject.id)}">+ Známka</button><button class="text-button compact" type="button" data-action="edit-subject" data-id="${escapeHtml(subject.id)}">Předmět</button></div>
    </article>`;
  }).join('');
  const absences = attendance.filter((record) => record.status === 'ABSENT').length;
  const late = attendance.filter((record) => record.status === 'LATE').length;
  const early = attendance.filter((record) => record.status === 'EARLY').length;
  const attendanceCard = state.settings.attendance.enabled
    ? `<section class="setting-card"><h2>Docházka</h2><p>Zapsané záznamy v aktuálním školním roce. Plánované absence se do přehledu promítnou po odučení hodiny.</p><div class="button-row"><span class="tag">Absence ${absences}</span><span class="tag">Pozdní ${late}</span><span class="tag">Brzké ${early}</span><span class="tag">Limit ${escapeHtml(state.settings.attendance.thresholdPercent)} %</span></div></section>`
    : `<section class="setting-card"><h2>Docházka</h2><p>Sledování absence je vypnuté. Zapneš ho v Nastavení v části Školní rok a oblast.</p></section>`;
  return `<div class="page-heading"><div><div class="eyebrow">${escapeHtml(state.settings.schoolYear)} · ${escapeHtml(state.settings.semester)}. pololetí</div><h1>Předměty</h1><p class="page-description">Průměry, vývoj známek a docházka na jednom místě.</p></div><div class="button-row"><button class="secondary-button" type="button" data-action="add-subject">+ Předmět</button><button class="action-button" type="button" data-action="add-grade">+ Známka</button></div></div>
    <div class="grid"><section class="setting-card overall-card"><span class="muted">Celkový vážený průměr</span><div class="average">${overall === null ? '—' : overall.toFixed(2).replace('.', ',')} <small>z aktuálního pololetí</small></div><small>Hvězdička se do průměru nezapočítává.</small></section>
    <section class="setting-card"><h2>Jak počítáme průměr?</h2><p>Známka s vyšší vahou má větší vliv. Mínus (například 2−) znamená půl stupně navíc. Váha může být od 1 do 10, hvězdička je jen poznámka.</p></section>
    ${attendanceCard}</div>
    <div class="section-heading"><h2>Předměty</h2><span class="muted">${state.subjects.length} ${state.subjects.length === 1 ? 'předmět' : 'předmětů'}</span></div>
    <div class="grid">${subjectCards || '<div class="empty-state">Přidej první předmět.</div>'}</div>`;
}

function renderSettings() {
  const settings = state.settings;
  const holidays = state.holidays.map((holiday, index) => `<div class="grade-row"><span class="tag">${holiday.source === 'calendar' ? 'K' : 'R'}</span><span><strong>${escapeHtml(holiday.name)}</strong><small class="muted" style="display:block">${escapeHtml(holiday.from)} – ${escapeHtml(holiday.to)}</small></span><button class="danger-button compact" type="button" data-action="delete-holiday" data-index="${index}">Smazat</button></div>`).join('');
  const syncStatus = syncConflict ? 'Konflikt – vyžaduje kontrolu' : watchedFile ? 'Sledování souboru' : 'Pouze lokálně';
  return `<div class="page-heading"><div><div class="eyebrow">Podle tebe</div><h1>Nastavení</h1><p class="page-description">Tvá data zůstávají na tomto zařízení.</p></div><span class="sync-status">Pouze lokálně</span></div>
    <div class="grid">
      <section class="setting-card"><h2>Upozornění</h2><p>Upozornění fungují, když máš Školníček otevřený. Prohlížeč je může zobrazit na ploše i mobilu.</p>
        <label class="checkbox-field"><input type="checkbox" id="notifications-enabled" ${settings.notifications.enabled ? 'checked' : ''}> Povolit upozornění</label>
        <div class="field-grid"><div class="field"><label for="lesson-lead">Před hodinou (minuty)</label><input id="lesson-lead" type="number" min="0" max="60" value="${escapeHtml(settings.notifications.lessonLead ?? 5)}"></div><div class="field"><label for="test-reminder-hour">Písemka den předem (hodina)</label><input id="test-reminder-hour" type="number" min="8" max="23" value="${escapeHtml(settings.notifications.testReminderHour ?? 18)}"></div></div>
        <button class="secondary-button" type="button" data-action="save-notifications">Uložit upozornění</button> <button class="text-button" type="button" data-action="test-notification">Vyzkoušet</button>
      </section>
      <section class="setting-card"><h2>Volno a prázdniny</h2><p>Přidej datum nebo rozsah dní bez výuky. Běžný rozvrh se tím nepřepíše.</p><button class="secondary-button" type="button" data-action="add-holiday">+ Přidat volno</button><div class="divider"></div><div class="grade-list">${holidays || '<span class="muted">Zatím nemáš zadané žádné volno.</span>'}</div></section>
    </div>
    <section class="setting-card" style="margin-top:14px"><div class="panel-heading"><div><h2>Školní rok, oblast a zvonění</h2><p>Pololetí, kraj pro svátky a prázdniny, časy hodin včetně nulté hodiny.</p></div><button class="secondary-button" type="button" data-action="edit-settings">Upravit</button></div>
      <div class="button-row"><span class="tag">${escapeHtml(settings.schoolYear)}</span><span class="tag">${escapeHtml(settings.semester)}. pololetí</span><span class="tag">${escapeHtml(regionLabel(settings.region))}</span><span class="tag">Docházka ${settings.attendance.enabled ? 'zapnutá' : 'vypnutá'}</span></div>
      <div class="button-row" style="margin-top:9px">${settings.bells.map((bell) => `<span class="tag">H${bell.slot}: ${escapeHtml(bell.start)}–${escapeHtml(bell.end)}</span>`).join('')}</div>
      <p style="margin-bottom:0">Konec 1. pololetí: <strong>${escapeHtml(settings.semesterBreak)}</strong> · konec školního roku: <strong>${escapeHtml(settings.schoolYearEnd)}</strong></p>
    </section>
    <section class="setting-card" style="margin-top:14px"><div class="panel-heading"><div><h2>Výchozí rozvrh</h2><p>Uprav rozvrh pro vybraný všední den. Suplování ho nepřepíše.</p></div><button class="secondary-button" type="button" data-action="edit-default-schedule">Upravit rozvrh</button></div></section>
    <section class="setting-card" style="margin-top:14px"><div class="panel-heading"><div><h2>Synchronizace zařízení</h2><p>Bez cizího cloudového účtu. Použij záložní JSON nebo sdílený soubor přes Syncthing.</p></div><span class="sync-status">${syncStatus}</span></div>
      <div class="button-row"><button class="secondary-button" type="button" data-action="pair-device">Vygenerovat párovací kód</button><button class="secondary-button" type="button" data-action="receive-pair">Přijmout data z kódu</button><button class="secondary-button" type="button" data-action="choose-sync-file">Vybrat soubor pro Syncthing</button><button class="text-button" type="button" data-action="sync-now">Synchronizovat nyní</button></div>
      ${syncConflict ? '<div class="warning">Na zařízení i ve sdíleném souboru jsou změny. Vyber, kterou verzi chceš ponechat.<div class="button-row" style="margin-top:9px"><button class="secondary-button compact" type="button" data-action="take-remote">Načíst sdílený soubor</button><button class="text-button compact" type="button" data-action="sync-now">Ponechat toto zařízení</button></div></div>' : ''}
      ${watchedFile ? `<p class="muted">Soubor: <strong>${escapeHtml(watchedFile.name)}</strong>. Změny kontroluji, když je aplikace otevřená.</p>` : ''}
      <p><strong>Syncthing ve třech krocích:</strong> Ve Správci souborů otevři sdílenou složku Syncthingu, ulož do ní stažený soubor <code>rozvrh-data.json</code> a na druhém zařízení zvol stejný soubor. V podporovaném prohlížeči lze soubor také vybrat přímo výše. Jinde použij stažení a následný import zálohy.</p>
    </section>
    <section class="setting-card" style="margin-top:14px"><h2>Záloha a obnova</h2><p>Exportuj čitelný JSON a ulož ho třeba do složky synchronizované přes Syncthing. Import nahradí aktuální data.</p>
      <div class="button-row"><button class="action-button" type="button" data-action="export">Stáhnout zálohu</button><label class="secondary-button" for="import-file">Obnovit ze souboru<input class="hidden" id="import-file" type="file" accept="application/json,.json"></label><button class="text-button" type="button" data-action="reset-demo">Obnovit ukázková data</button></div>
    </section>`;
}

function safeMainNode(node) {
  if (node.nodeType === Node.TEXT_NODE) return document.createTextNode(node.nodeValue);
  if (node.nodeType !== Node.ELEMENT_NODE) return null;
  const allowedTags = new Set(['article', 'button', 'code', 'div', 'h1', 'h2', 'h3', 'label', 'p', 'section', 'small', 'span', 'strong']);
  if (!allowedTags.has(node.localName)) return null;
  const safeNode = document.createElement(node.localName);
  for (const attribute of node.attributes) {
    const name = attribute.name.toLowerCase();
    const value = attribute.value;
    if (name === 'class' || name === 'role' || name === 'type' || name === 'aria-label' || name.startsWith('data-')) {
      safeNode.setAttribute(name, value);
    } else if (name === 'tabindex' && /^-?\d+$/.test(value)) {
      safeNode.setAttribute(name, value);
    } else if (name === 'style') {
      const declarations = value.split(';').map((declaration) => declaration.trim()).filter(Boolean);
      const safeDeclarations = declarations.filter((declaration) =>
        /^(?:margin-top:\d+px|display:block|background:hsl\(\d{1,3} 55% 90%\)|color:hsl\(\d{1,3} 50% 24%\))$/.test(declaration));
      if (safeDeclarations.length) safeNode.setAttribute('style', safeDeclarations.join(';'));
    }
  }
  for (const child of node.childNodes) {
    const safeChild = safeMainNode(child);
    if (safeChild) safeNode.append(safeChild);
  }
  return safeNode;
}

function render() {
  const markup = screen === 'schedule' ? renderSchedule() :
    screen === 'exams' ? renderExams() :
      screen === 'grades' ? renderGrades() : renderSettings();
  const parsed = new DOMParser().parseFromString(markup, 'text/html');
  const fragment = document.createDocumentFragment();
  for (const child of parsed.body.childNodes) {
    const safeChild = safeMainNode(child);
    if (safeChild) fragment.append(safeChild);
  }
  main.replaceChildren(fragment);
  document.querySelectorAll('.nav-item').forEach((item) => {
    item.classList.toggle('active', item.dataset.screen === screen);
    if (item.dataset.screen === screen) item.setAttribute('aria-current', 'page');
    else item.removeAttribute('aria-current');
  });
  document.querySelector('#today-shortcut').classList.toggle('hidden', screen === 'schedule');
}

function subjectOptions(selected = '') {
  return state.subjects.map((subject) => `<option value="${escapeHtml(subject.id)}" ${selected === subject.id ? 'selected' : ''}>${escapeHtml(subject.name)} (${escapeHtml(subject.abbr)})</option>`).join('');
}

function showDialog(content) {
  dialogContent.innerHTML = content;
  if (!dialog.open) dialog.showModal();
  dialog.querySelector('input,select,textarea')?.focus();
}

function dialogTitle(title) {
  return `<div class="dialog-title-row"><h2 id="dialog-title">${escapeHtml(title)}</h2><button class="close-dialog" type="button" data-action="close-dialog" aria-label="Zavřít">×</button></div>`;
}

function dialogActions(saveText = 'Uložit') {
  return `<div class="dialog-actions"><button class="text-button" type="button" data-action="close-dialog">Zrušit</button><button class="action-button" type="submit">${escapeHtml(saveText)}</button></div>`;
}

function openExamForm(exam = null) {
  showDialog(`<input type="hidden" name="formType" value="exam"><input type="hidden" name="id" value="${escapeHtml(exam?.id ?? '')}">
    ${dialogTitle(exam ? 'Upravit písemku' : 'Nová písemka')}
    <div class="field"><label for="exam-title">Název písemky</label><input id="exam-title" name="title" required maxlength="100" value="${escapeHtml(exam?.title ?? '')}" placeholder="Například Čtvrtletní práce"></div>
    <div class="field-grid"><div class="field"><label for="exam-date">Datum</label><input id="exam-date" name="date" type="date" required value="${escapeHtml(exam?.date ?? selectedDate)}"></div><div class="field"><label for="exam-subject">Předmět</label><select id="exam-subject" name="subjectId" required>${subjectOptions(exam?.subjectId)}</select></div></div>
    <div class="field"><label for="exam-description">Popis nebo poznámka</label><textarea id="exam-description" name="description" maxlength="1000" placeholder="Co si zopakovat?">${escapeHtml(exam?.description ?? '')}</textarea></div>
    ${dialogActions(exam ? 'Uložit změny' : 'Naplánovat')}`);
}

function openGradeForm(subjectId = '', exam = null) {
  showDialog(`<input type="hidden" name="formType" value="grade"><input type="hidden" name="examId" value="${escapeHtml(exam?.id ?? '')}">
    ${dialogTitle(exam ? 'Výsledek písemky' : 'Přidat známku')}
    ${exam ? `<p class="muted">${escapeHtml(exam.title)} · známka se přidá do předmětu a písemka se uzavře.</p>` : ''}
    <div class="field-grid"><div class="field"><label for="grade-subject">Předmět</label><select id="grade-subject" name="subjectId" required>${subjectOptions(subjectId || exam?.subjectId)}</select></div>
    <div class="field"><label for="grade-value">Známka</label><select id="grade-value" name="value" required>${gradeValues.map((value) => `<option value="${value}">${value}</option>`).join('')}</select></div></div>
    <div class="field-grid"><div class="field"><label for="grade-weight">Váha (1–10)</label><input id="grade-weight" type="number" name="weight" min="1" max="10" value="1" required></div><div class="field"><label for="grade-date">Datum</label><input id="grade-date" type="date" name="date" value="${escapeHtml(exam?.date ?? selectedDate)}"></div></div>
    <label class="checkbox-field"><input type="checkbox" name="star"> Přidat hvězdičku *</label>${dialogActions(exam ? 'Uzavřít písemku' : 'Přidat známku')}`);
}

function openSubjectForm(subject = null) {
  showDialog(`<input type="hidden" name="formType" value="subject"><input type="hidden" name="id" value="${escapeHtml(subject?.id ?? '')}">
    ${dialogTitle(subject ? 'Upravit předmět' : 'Nový předmět')}
    <div class="field"><label for="subject-name">Název</label><input id="subject-name" name="name" required maxlength="60" value="${escapeHtml(subject?.name ?? '')}"></div>
    <div class="field"><label for="subject-abbr">Zkratka</label><input id="subject-abbr" name="abbr" required maxlength="8" value="${escapeHtml(subject?.abbr ?? '')}"></div>
    ${dialogActions(subject ? 'Uložit změny' : 'Přidat předmět')}`);
}

function getOverride(date, sourceId) {
  return state.exceptions.find((exception) => exception.date === date)?.lessons.find((lesson) => lesson.sourceId === sourceId);
}

function openLessonForm(lesson = null, isExtra = false) {
  const current = lesson ? { ...lesson, ...getOverride(selectedDate, lesson.sourceId) } : null;
  const subject = current ? subjectFor(current.subjectId) : null;
  const relatedExams = current ? state.exams.filter((exam) => exam.date === selectedDate && !exam.gradeId &&
    (exam.lessonId === current.sourceId || (!exam.lessonId && exam.subjectId === current.subjectId))) : [];
  showDialog(`<input type="hidden" name="formType" value="lesson"><input type="hidden" name="sourceId" value="${escapeHtml(current?.sourceId ?? '')}"><input type="hidden" name="lessonId" value="${escapeHtml(isExtra ? current?.id ?? '' : '')}"><input type="hidden" name="extra" value="${isExtra ? 'true' : 'false'}">
    ${dialogTitle(current ? 'Úprava hodiny · jen tento den' : 'Mimořádná hodina')}
    <p class="muted">${escapeHtml(formattedDate(selectedDate))} · výchozí rozvrh zůstane beze změny.</p>
    ${current ? `<section class="detail-info"><span class="tag ${current.changed ? 'green' : ''}">${current.dropped ? 'Odpadá' : current.note ? 'Praktikum / suplování' : current.changed ? 'Suplování' : 'Pravidelná hodina'}</span><strong>${escapeHtml(subject.name)} · ${escapeHtml(subject.abbr)}</strong><small>${escapeHtml(current.start)}–${escapeHtml(current.end)} · ${escapeHtml(current.room || 'bez místnosti')} · ${escapeHtml(current.teacher || 'učitel není zadán')}</small>${relatedExams.length ? `<small>Písemky: ${relatedExams.map((exam) => escapeHtml(exam.title)).join(', ')}</small>` : '<small>K této hodině není připojená žádná písemka.</small>'}</section>` : ''}
    <div class="field-grid"><div class="field"><label for="lesson-subject">Předmět</label><select id="lesson-subject" name="subjectId" required>${subjectOptions(current?.subjectId)}</select></div><div class="field"><label for="lesson-slot">Hodina</label><select id="lesson-slot" name="slot">${Array.from({ length: 10 }, (_, i) => `<option value="${i}" ${Number(current?.slot ?? 1) === i ? 'selected' : ''}>${i === 0 ? 'H0 · nultá hodina' : `${i}. hodina`}</option>`).join('')}</select></div></div>
    <div class="field-grid"><div class="field"><label for="lesson-start">Začátek</label><input id="lesson-start" type="time" name="start" required value="${escapeHtml(current?.start ?? state.settings.bells.find((bell) => bell.slot === 0)?.start ?? '07:00')}"></div><div class="field"><label for="lesson-end">Konec</label><input id="lesson-end" type="time" name="end" required value="${escapeHtml(current?.end ?? state.settings.bells.find((bell) => bell.slot === 0)?.end ?? '07:45')}"></div></div>
    <div class="field-grid"><div class="field"><label for="lesson-teacher">Učitel</label><input id="lesson-teacher" name="teacher" maxlength="80" value="${escapeHtml(current?.teacher ?? '')}"></div><div class="field"><label for="lesson-room">Místnost</label><input id="lesson-room" name="room" maxlength="40" value="${escapeHtml(current?.room ?? '')}"></div></div>
    <div class="field"><label for="lesson-note">Poznámka (např. praktikum)</label><input id="lesson-note" name="note" maxlength="200" value="${escapeHtml(current?.note ?? '')}"></div>
    ${current && !isExtra ? '<label class="checkbox-field"><input type="checkbox" name="dropped" ' + (current.dropped ? 'checked' : '') + '> Tato hodina odpadá</label>' : ''}
    ${current && !isExtra ? '<div class="button-row" style="margin-top:15px"><button class="text-button" type="button" data-action="reset-lesson" data-id="' + escapeHtml(current.sourceId) + '">Vrátit výchozí stav</button></div>' : ''}
    ${dialogActions(current ? 'Uložit změnu' : 'Přidat hodinu')}`);
}

function openHolidayForm() {
  showDialog(`<input type="hidden" name="formType" value="holiday">${dialogTitle('Přidat volno nebo prázdniny')}
    <div class="field"><label for="holiday-name">Název</label><input id="holiday-name" name="name" required maxlength="80" placeholder="Jarní prázdniny"></div>
    <div class="field-grid"><div class="field"><label for="holiday-from">Od</label><input id="holiday-from" type="date" name="from" required value="${selectedDate}"></div><div class="field"><label for="holiday-to">Do</label><input id="holiday-to" type="date" name="to" required value="${selectedDate}"></div></div>
    ${dialogActions('Přidat volno')}`);
}

function openSettingsForm() {
  const settings = state.settings;
  const regions = Object.entries(regionNames).map(([id, label]) => `<option value="${id}" ${settings.region === id ? 'selected' : ''}>${escapeHtml(label)}</option>`).join('');
  showDialog(`<input type="hidden" name="formType" value="settings">${dialogTitle('Školní rok, oblast a zvonění')}
    <div class="field-grid"><div class="field"><label for="school-year-end">Konec školního roku</label><input id="school-year-end" type="date" name="schoolYearEnd" value="${escapeHtml(settings.schoolYearEnd)}"></div><div class="field"><label for="school-year">Školní rok</label><input id="school-year" name="schoolYear" pattern="[0-9]{4}/[0-9]{4}" value="${escapeHtml(settings.schoolYear)}"></div></div>
    <div class="field-grid"><div class="field"><label for="semester">Pololetí</label><select id="semester" name="semester"><option value="1" ${settings.semester === 1 ? 'selected' : ''}>1. pololetí</option><option value="2" ${settings.semester === 2 ? 'selected' : ''}>2. pololetí</option></select></div><div class="field"><label for="semester-break">Konec 1. pololetí</label><input id="semester-break" type="date" name="semesterBreak" value="${escapeHtml(settings.semesterBreak)}"></div></div>
    <div class="field-grid"><div class="field"><label for="region">Kraj pro svátky a prázdniny</label><select id="region" name="region"><option value="">Bez oblasti</option>${regions}</select></div><div class="field"><label for="spring-turnus">Turnus jarních prázdnin</label><select id="spring-turnus" name="springTurnus">${Array.from({ length: 7 }, (_, turnus) => `<option value="${turnus}" ${Number(settings.springTurnus) === turnus ? 'selected' : ''}>${turnus === 0 ? 'Výchozí podle kraje' : `${turnus}. turnus`}</option>`).join('')}</select></div></div>
    <label class="checkbox-field"><input type="checkbox" name="attendanceEnabled" ${settings.attendance.enabled ? 'checked' : ''}> Sledovat docházku</label>
    <div class="field-grid"><div class="field"><label for="attendance-scope">Období docházky</label><select id="attendance-scope" name="attendanceScope"><option value="SEMESTER" ${settings.attendance.scope === 'SEMESTER' ? 'selected' : ''}>Aktuální pololetí</option><option value="SCHOOL_YEAR" ${settings.attendance.scope === 'SCHOOL_YEAR' ? 'selected' : ''}>Celý školní rok</option></select></div><div class="field"><label for="attendance-limit">Limit absence (%)</label><input id="attendance-limit" type="number" min="0" max="100" name="attendanceThreshold" value="${escapeHtml(settings.attendance.thresholdPercent)}"></div></div>
    <div class="field-grid">${Array.from({ length: 10 }, (_, index) => {
      const bell = settings.bells.find((item) => item.slot === index) ?? { start: '', end: '' };
      const label = index === 0 ? 'H0 · nultá hodina' : `${index}. hodina`;
      return `<div class="field"><label>${label}</label><div class="field-grid"><input aria-label="Začátek ${label}" type="time" name="bellStart${index}" value="${escapeHtml(bell.start)}"><input aria-label="Konec ${label}" type="time" name="bellEnd${index}" value="${escapeHtml(bell.end)}"></div></div>`;
    }).join('')}</div>${dialogActions('Uložit nastavení')}`);
}

function openScheduleForm(weekday = null) {
  const dateWeekday = parseDate(selectedDate).getDay();
  const selectedWeekday = weekday ?? (dateWeekday >= 1 && dateWeekday <= 5 ? dateWeekday : 1);
  const lessons = state.schedule.filter((lesson) => lesson.weekday === selectedWeekday);
  const rows = Array.from({ length: 10 }, (_, slot) => {
    const lesson = lessons.find((item) => item.slot === slot);
    const bell = state.settings.bells.find((item) => item.slot === slot) ?? {
      start: `${String(7 + slot).padStart(2, '0')}:00`,
      end: `${String(7 + slot).padStart(2, '0')}:45`,
    };
    const label = slot === 0 ? 'H0 · nultá hodina' : `${slot}. hodina`;
    return `<div class="default-schedule-row" draggable="true" data-default-row="${slot}">
      <div class="default-row-handle" data-default-drag>⠿ <span>${label} · přetáhni pro prohození</span></div>
      <div class="field-grid default-row-fields">
      <div class="field"><label for="default-subject-${slot}">${label} · předmět</label><select id="default-subject-${slot}" name="subject${slot}"><option value="">Bez hodiny</option>${subjectOptions(lesson?.subjectId)}</select></div>
      <div class="field-grid"><div class="field"><label for="default-start-${slot}">Od</label><input id="default-start-${slot}" type="time" name="start${slot}" value="${escapeHtml(lesson?.start ?? bell.start)}"></div><div class="field"><label for="default-end-${slot}">Do</label><input id="default-end-${slot}" type="time" name="end${slot}" value="${escapeHtml(lesson?.end ?? bell.end)}"></div></div>
      <div class="field-grid"><div class="field"><label for="default-teacher-${slot}">Učitel</label><input id="default-teacher-${slot}" name="teacher${slot}" maxlength="80" value="${escapeHtml(lesson?.teacher ?? '')}"></div><div class="field"><label for="default-room-${slot}">Místnost</label><input id="default-room-${slot}" name="room${slot}" maxlength="40" value="${escapeHtml(lesson?.room ?? '')}"></div></div>
      </div>
    </div>`;
  }).join('<div class="divider"></div>');
  showDialog(`<input type="hidden" name="formType" value="defaultSchedule">${dialogTitle('Výchozí rozvrh')}
    <p class="muted">Předmět i údaje hodiny můžeš přetáhnout na jinou hodinu.</p>
    <div class="field-grid"><div class="field"><label for="default-weekday">Den v týdnu</label><select id="default-weekday" name="weekday">${['Pondělí', 'Úterý', 'Středa', 'Čtvrtek', 'Pátek'].map((name, index) => `<option value="${index + 1}" ${selectedWeekday === index + 1 ? 'selected' : ''}>${name}</option>`).join('')}</select></div><div class="field"><label>&nbsp;</label><button class="secondary-button" type="button" data-action="load-default-day">Načíst vybraný den</button></div></div>
    <div class="default-schedule-rows">${rows}</div>${dialogActions('Uložit výchozí rozvrh')}`);
}

function swapDefaultRows(firstSlot, secondSlot) {
  if (!firstSlot || !secondSlot || firstSlot === secondSlot) return;
  const first = dialogContent.querySelector(`[data-default-row="${firstSlot}"]`);
  const second = dialogContent.querySelector(`[data-default-row="${secondSlot}"]`);
  if (!first || !second) return;
  const firstFields = [...first.querySelectorAll('select,input')];
  const secondFields = [...second.querySelectorAll('select,input')];
  firstFields.forEach((field, index) => {
    const value = field.value;
    field.value = secondFields[index].value;
    secondFields[index].value = value;
  });
  showToast('Hodiny prohozeny. Změnu potvrď uložením rozvrhu.');
}

function saveException(date, change, extra = false) {
  let exception = state.exceptions.find((item) => item.date === date);
  if (!exception) {
    exception = { date, lessons: [] };
    state.exceptions.push(exception);
  }
  if (extra) {
    const existing = exception.lessons.find((item) => item.id === change.id);
    if (existing) Object.assign(existing, change);
    else exception.lessons.push(change);
  }
  else {
    const existing = exception.lessons.find((item) => item.sourceId === change.sourceId);
    if (existing) Object.assign(existing, change);
    else exception.lessons.push(change);
  }
}

function getLessonBySource(date, sourceId) {
  return getScheduleForDate(state, date).lessons.find((lesson) => lesson.sourceId === sourceId || lesson.id === sourceId);
}

function handleFormSubmit(event) {
  event.preventDefault();
  const data = new FormData(dialogForm);
  const type = data.get('formType');
  if (type === 'exam') {
    const existing = state.exams.find((exam) => exam.id === data.get('id'));
    const date = data.get('date');
    const subjectId = data.get('subjectId');
    const match = getScheduleForDate(state, date).lessons.find((lesson) => !lesson.dropped && lesson.subjectId === subjectId);
    const record = {
      id: existing?.id ?? crypto.randomUUID(), title: data.get('title').trim(), description: data.get('description').trim(),
      subjectId, date, lessonId: match?.sourceId ?? null, gradeId: existing?.gradeId ?? null,
      periodId: periodIdFor(state.settings),
    };
    if (existing) Object.assign(existing, record);
    else state.exams.push(record);
    showToast(match ? 'Písemka je navázaná na hodinu.' : 'Písemka uložena · předmět ten den nemá hodinu.');
  } else if (type === 'grade') {
    const exam = state.exams.find((item) => item.id === data.get('examId'));
    const grade = {
      id: crypto.randomUUID(), subjectId: data.get('subjectId'), value: data.get('value'),
      weight: Math.min(10, Math.max(1, Number(data.get('weight')))), star: data.get('star') === 'on',
      date: data.get('date') || selectedDate, periodId: periodIdFor(state.settings),
    };
    state.grades.push(grade);
    if (exam) exam.gradeId = grade.id;
    showToast(exam ? 'Písemka uzavřena a známka připsána.' : 'Známka přidána.');
  } else if (type === 'subject') {
    const existing = state.subjects.find((subject) => subject.id === data.get('id'));
    const subject = { id: existing?.id ?? crypto.randomUUID(), name: data.get('name').trim(), abbr: data.get('abbr').trim() };
    if (existing) Object.assign(existing, subject);
    else state.subjects.push(subject);
    showToast(existing ? 'Předmět upraven.' : 'Předmět přidán.');
  } else if (type === 'lesson') {
    const sourceId = data.get('sourceId');
    const isExtra = data.get('extra') === 'true';
    const item = {
      id: isExtra ? data.get('lessonId') || crypto.randomUUID() : sourceId, sourceId: isExtra ? undefined : sourceId, extra: isExtra,
      subjectId: data.get('subjectId'), slot: Number(data.get('slot')), teacher: data.get('teacher').trim(),
      room: data.get('room').trim(), start: data.get('start'), end: data.get('end'),
      note: data.get('note').trim(), dropped: data.get('dropped') === 'on',
    };
    if (isExtra) saveException(selectedDate, item, true);
    else saveException(selectedDate, item);
    showToast(isExtra ? 'Mimořádná hodina přidána.' : 'Změna platí jen pro tento den.');
  } else if (type === 'holiday') {
    const from = data.get('from');
    const to = data.get('to');
    if (from > to) {
      showToast('Datum „od“ nemůže být po datu „do“.');
      return;
    }
    state.holidays.push({ from, to, name: data.get('name').trim(), source: '' });
    showToast('Volno přidáno do kalendáře.');
  } else if (type === 'settings') {
    const schoolYearEnd = data.get('schoolYearEnd');
    const schoolYear = data.get('schoolYear').trim();
    if (!/^\d{4}\/\d{4}$/.test(schoolYear)) {
      showToast('Školní rok zadej ve formátu 2025/2026.');
      return;
    }
    state.settings.schoolYearEnd = schoolYearEnd;
    state.settings.schoolYear = schoolYear;
    state.settings.semester = Number(data.get('semester')) === 2 ? 2 : 1;
    state.settings.semesterBreak = data.get('semesterBreak');
    state.settings.region = data.get('region');
    state.settings.springTurnus = Math.min(6, Math.max(0, Number(data.get('springTurnus'))));
    state.settings.attendance.enabled = data.get('attendanceEnabled') === 'on';
    state.settings.attendance.scope = data.get('attendanceScope') === 'SCHOOL_YEAR' ? 'SCHOOL_YEAR' : 'SEMESTER';
    state.settings.attendance.thresholdPercent = Math.min(100, Math.max(0, Number(data.get('attendanceThreshold'))));
    state.settings.bells = Array.from({ length: 10 }, (_, slot) => ({
      slot, start: data.get(`bellStart${slot}`), end: data.get(`bellEnd${slot}`),
    })).filter((bell) => bell.start && bell.end);
    showToast('Nastavení školního roku a zvonění uloženo.');
  } else if (type === 'defaultSchedule') {
    const weekday = Number(data.get('weekday'));
    const previousLessons = state.schedule.filter((lesson) => lesson.weekday === weekday);
    const nextLessons = [];
    for (let slot = 0; slot <= 9; slot += 1) {
      const subjectId = data.get(`subject${slot}`);
      if (!subjectId) continue;
      const start = data.get(`start${slot}`);
      const end = data.get(`end${slot}`);
      if (!start || !end || start >= end) {
        showToast(`Zkontroluj čas ${slot}. hodiny.`);
        return;
      }
      const previous = previousLessons.find((lesson) => lesson.slot === slot);
      nextLessons.push({
        id: previous?.id ?? crypto.randomUUID(), weekday, slot, subjectId, start, end,
        teacher: data.get(`teacher${slot}`).trim(), room: data.get(`room${slot}`).trim(),
      });
    }
    state.schedule = state.schedule.filter((lesson) => lesson.weekday !== weekday).concat(nextLessons);
    showToast('Výchozí rozvrh uložen.');
  }
  dialog.close();
  save();
  render();
}

function exportData({ pairing = false } = {}) {
  const backup = structuredClone(state);
  if (pairing && pairCode) backup.pairingCode = pairCode;
  const blob = new Blob([JSON.stringify(backup, null, 2)], { type: 'application/json' });
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = 'rozvrh-data.json';
  link.click();
  setTimeout(() => URL.revokeObjectURL(link.href), 1000);
}

async function importFile(file, expectedCode = '') {
  try {
    const imported = JSON.parse(await file.text());
    if (!isValidBackup(imported)) throw new Error('Záloha nemá očekávaný formát.');
    if (expectedCode && imported.pairingCode !== expectedCode) throw new Error('Párovací kód nesouhlasí s vybraným souborem.');
    delete imported.pairingCode;
    state = normalizeState(imported);
    syncConflict = false;
    if (watchedFile && watchedFile.name === file.name) watchedFileTimestamp = file.lastModified;
    save();
    render();
    showToast('Záloha byla úspěšně obnovena.');
  } catch (error) {
    showToast(error instanceof Error ? error.message : 'Soubor se nepodařilo načíst.');
  }
}

async function askNotificationPermission() {
  if (!('Notification' in window)) {
    showToast('Tento prohlížeč oznámení nepodporuje.');
    return false;
  }
  if (Notification.permission === 'granted') return true;
  if (Notification.permission === 'denied') {
    showToast('Povol oznámení v nastavení prohlížeče.');
    return false;
  }
  return (await Notification.requestPermission()) === 'granted';
}

function sendNotification(title, body, key) {
  const sent = JSON.parse(localStorage.getItem('skolnicek-notified') ?? '[]');
  if (sent.includes(key)) return;
  new Notification(title, { body, icon: './icon.svg', tag: key });
  localStorage.setItem('skolnicek-notified', JSON.stringify([...sent.slice(-100), key]));
}

async function checkNotifications() {
  const options = state.settings.notifications;
  if (!options.enabled || !('Notification' in window) || Notification.permission !== 'granted') return;
  const now = new Date();
  const today = dateISO(now);
  const lessonPlan = getScheduleForDate(state, today);
  const lead = Number(options.lessonLead ?? 5);
  for (const lesson of lessonPlan.lessons.filter((item) => !item.dropped)) {
    const [hour, minute] = lesson.start.split(':').map(Number);
    const starts = new Date(now.getFullYear(), now.getMonth(), now.getDate(), hour, minute);
    if (starts > now && starts.getTime() - now.getTime() <= lead * 60_000) {
      sendNotification(`Za chvíli: ${subjectFor(lesson.subjectId).name}`, `${lesson.start} · ${lesson.room || 'bez místnosti'}`, `lesson-${today}-${lesson.sourceId}`);
    }
  }
  for (const exam of state.exams.filter((item) => !item.gradeId)) {
    const dayBefore = addDays(parseDate(exam.date), -1);
    if (dateISO(dayBefore) === today && now.getHours() >= Number(options.testReminderHour ?? 18)) {
      sendNotification('Zítra píšeš písemku', exam.title, `exam-eve-${exam.id}`);
    }
    const daysUntilExam = (parseDate(exam.date) - parseDate(today)) / 86_400_000;
    if (daysUntilExam > 0 && daysUntilExam <= 8 && now.getHours() >= 10 && (now.getDay() === 6 || now.getDay() === 0)) {
      sendNotification('Příští týden tě čeká písemka', exam.title, `exam-weekend-${exam.id}`);
    }
  }
}

function generatePairingCode() {
  const randomValues = new Uint32Array(1);
  do {
    crypto.getRandomValues(randomValues);
  } while (randomValues[0] >= 4_294_000_000);
  pairCode = String(Math.floor(randomValues[0] / 4_294)).padStart(6, '0');
  exportData({ pairing: true });
  showDialog(`${dialogTitle('Párovací kód je připravený')}<div class="empty-state"><div class="eyebrow">Jednorázový přenos</div><div class="average">${pairCode}</div><p>Soubor <strong>rozvrh-data.json</strong> se stáhl. Přenes ho na druhé zařízení spolu s tímto kódem a zvol „Přijmout data z kódu“.</p></div><div class="dialog-actions"><button class="action-button" type="button" data-action="close-dialog">Rozumím</button></div>`);
}

async function chooseSyncFile() {
  if (!('showSaveFilePicker' in window)) {
    showToast('Přímé sledování souboru podporují jen některé prohlížeče. Použij export a import.');
    return;
  }
  try {
    watchedFile = await window.showSaveFilePicker({
      suggestedName: 'rozvrh-data.json',
      types: [{ description: 'Záloha Školníčku', accept: { 'application/json': ['.json'] } }],
    });
    await syncWatchedFile();
    watchedFileTimestamp = (await watchedFile.getFile()).lastModified;
    render();
    showToast('Synchronizační soubor je připraven.');
    watchFileChanges();
  } catch (error) {
    if (error.name !== 'AbortError') showToast('Soubor se nepodařilo vybrat.');
  }
}

async function syncWatchedFile() {
  if (!watchedFile) {
    showToast('Nejprve vyber soubor pro synchronizaci.');
    return;
  }
  try {
    const permission = await watchedFile.requestPermission({ mode: 'readwrite' });
    if (permission !== 'granted') throw new Error('Přístup k souboru nebyl povolen.');
    const writable = await watchedFile.createWritable();
    await writable.write(JSON.stringify(state, null, 2));
    await writable.close();
    watchedFileTimestamp = (await watchedFile.getFile()).lastModified;
    syncConflict = false;
    render();
    showToast('Data byla zapsána do synchronizačního souboru.');
  } catch {
    showToast('Zápis se nezdařil. Zkontroluj oprávnění k souboru.');
  }
}

function watchFileChanges() {
  clearInterval(fileWatchTimer);
  fileWatchTimer = setInterval(async () => {
    if (!watchedFile || document.hidden) return;
    try {
      const permission = await watchedFile.queryPermission({ mode: 'read' });
      if (permission !== 'granted') return;
      const file = await watchedFile.getFile();
      if (file.lastModified === watchedFileTimestamp) return;
      watchedFileTimestamp = file.lastModified;
      const incoming = JSON.parse(await file.text());
      if (!isValidBackup(incoming)) {
        showToast('Sdílený soubor nemá platný formát zálohy.');
        return;
      }
      if (state.updatedAt && new Date(state.updatedAt).getTime() > file.lastModified) {
        syncConflict = true;
        render();
        showToast('Soubor i zařízení mají změny. Vyber „Synchronizovat nyní“ pro své zařízení.');
        return;
      }
      state = incoming;
      syncConflict = false;
      save();
      render();
      showToast('Načtena novější verze sdíleného souboru.');
    } catch {
      showToast('Sdílený soubor se nepodařilo přečíst.');
    }
  }, 5000);
}

async function loadWatchedFile() {
  if (!watchedFile) return;
  try {
    if (await watchedFile.requestPermission({ mode: 'read' }) !== 'granted') throw new Error();
    const file = await watchedFile.getFile();
    if (confirm('Načtení sdíleného souboru nahradí místní data. Pokračovat?')) await importFile(file);
  } catch {
    showToast('Sdílený soubor se nepodařilo načíst.');
  }
}

function moveExam(examId, date, lessonId = null) {
  const exam = state.exams.find((item) => item.id === examId);
  if (!exam) return;
  exam.date = date;
  const dayLessons = getScheduleForDate(state, date).lessons.filter((lesson) => !lesson.dropped);
  const matchingLesson = lessonId
    ? dayLessons.find((lesson) => lesson.sourceId === lessonId || lesson.id === lessonId)
    : dayLessons.find((lesson) => lesson.subjectId === exam.subjectId);
  exam.lessonId = matchingLesson?.sourceId ?? null;
  save();
  render();
  showToast(matchingLesson ? 'Písemka přesunuta k vyučovací hodině.' : 'Písemka přesunuta, ale předmět ten den nemá hodinu.');
}

function moveLesson(sourceId, targetId) {
  const from = getLessonBySource(selectedDate, sourceId);
  const to = getLessonBySource(selectedDate, targetId);
  if (!from || !to || sourceId === targetId) return;
  const [hour, minute] = to.start.split(':').map(Number);
  const [endHour, endMinute] = from.end.split(':').map(Number);
  const [startHour, startMinute] = from.start.split(':').map(Number);
  const duration = endHour * 60 + endMinute - (startHour * 60 + startMinute);
  const nextEnd = hour * 60 + minute + duration;
  const start = to.start;
  const end = `${String(Math.floor(nextEnd / 60)).padStart(2, '0')}:${String(nextEnd % 60).padStart(2, '0')}`;
  if (from.extra) {
    const extra = state.exceptions.find((item) => item.date === selectedDate)?.lessons.find((item) => item.id === sourceId);
    if (extra) Object.assign(extra, { start, end, slot: to.slot });
  } else {
    saveException(selectedDate, { sourceId, start, end, slot: to.slot });
  }
  save();
  render();
  showToast('Hodina přesunuta jen pro tento den.');
}

function applyDrop(target) {
  if (!dragSource || !target) return;
  const lessonId = target.dataset.dropLesson;
  const date = target.dataset.dropDate;
  if (dragSource.type === 'exam' && date) moveExam(dragSource.id, date, lessonId ?? null);
  else if (dragSource.type === 'lesson' && lessonId) moveLesson(dragSource.id, lessonId);
  dragSource = null;
}

document.addEventListener('click', (event) => {
  const button = event.target.closest('[data-action]');
  const lessonCard = event.target.closest('[data-lesson]');
  if (movedByPointer) {
    movedByPointer = false;
    event.preventDefault();
    return;
  }
  if (button) {
    const { action, id, date } = button.dataset;
    if (action === 'today') {
      selectedDate = dateISO(new Date());
      weekStart = mondayOf(parseDate(selectedDate));
      showHolidaySchedule = false;
      render();
    } else if (action === 'print-week') {
      window.print();
    } else if (action === 'week-prev' || action === 'week-next') {
      weekStart = addDays(weekStart, action === 'week-prev' ? -7 : 7);
      selectedDate = dateISO(addDays(weekStart, Math.max(0, (parseDate(selectedDate) - weekStart) / 86_400_000)));
      showHolidaySchedule = false;
      render();
    } else if (action === 'select-date') {
      selectedDate = date;
      showHolidaySchedule = false;
      render();
    } else if (action === 'add-exam') openExamForm();
    else if (action === 'edit-exam') openExamForm(state.exams.find((exam) => exam.id === id));
    else if (action === 'finish-exam') openGradeForm('', state.exams.find((exam) => exam.id === id));
    else if (action === 'add-grade') openGradeForm(button.dataset.subject ?? '');
    else if (action === 'add-subject') openSubjectForm();
    else if (action === 'edit-subject') openSubjectForm(state.subjects.find((subject) => subject.id === id));
    else if (action === 'add-lesson') openLessonForm(null, true);
    else if (action === 'add-holiday') openHolidayForm();
    else if (action === 'delete-holiday') {
      state.holidays.splice(Number(button.dataset.index), 1);
      save(); render(); showToast('Volno odstraněno.');
    } else if (action === 'show-normal') {
      showHolidaySchedule = true; render();
    } else if (action === 'edit-settings') openSettingsForm();
    else if (action === 'edit-default-schedule') openScheduleForm();
    else if (action === 'load-default-day') openScheduleForm(Number(dialogForm.querySelector('[name="weekday"]').value));
    else if (action === 'close-dialog') dialog.close();
    else if (action === 'reset-lesson') {
      const exception = state.exceptions.find((item) => item.date === selectedDate);
      if (exception) {
        exception.lessons = exception.lessons.filter((item) => item.sourceId !== id);
        state.exceptions = state.exceptions.filter((item) => item.lessons.length);
      }
      save(); dialog.close(); render(); showToast('Hodina je zpět ve výchozím stavu.');
    } else if (action === 'export') exportData();
    else if (action === 'reset-demo') {
      if (confirm('Opravdu nahradit svá data ukázkovým rozvrhem?')) {
        state = normalizeState(createDemoState()); save(); render(); showToast('Ukázková data jsou připravena.');
      }
    } else if (action === 'save-notifications') {
      const enabled = document.querySelector('#notifications-enabled').checked;
      state.settings.notifications.enabled = enabled;
      state.settings.notifications.lessonLead = Math.min(60, Math.max(0, Number(document.querySelector('#lesson-lead').value)));
      state.settings.notifications.testReminderHour = Math.min(23, Math.max(8, Number(document.querySelector('#test-reminder-hour').value)));
      save(); render(); showToast(enabled ? 'Upozornění uložena.' : 'Upozornění vypnuta.');
      if (enabled) askNotificationPermission().then((granted) => {
        if (!granted) { state.settings.notifications.enabled = false; save(); render(); }
      });
    } else if (action === 'test-notification') {
      askNotificationPermission().then((granted) => {
        if (granted) new Notification('Školníček funguje', { body: 'Takhle budou vypadat tvoje upozornění.', icon: './icon.svg' });
      });
    } else if (action === 'pair-device') generatePairingCode();
    else if (action === 'receive-pair') {
      showDialog(`<input type="hidden" name="formType" value="pair"><input type="hidden" name="pairAction" value="receive">${dialogTitle('Přijmout data z kódu')}<p class="muted">Zadej šestimístný kód z druhého zařízení a vyber jeho soubor <strong>rozvrh-data.json</strong>.</p><div class="field"><label for="pair-code">Párovací kód</label><input id="pair-code" name="pairCode" inputmode="numeric" pattern="[0-9]{6}" minlength="6" maxlength="6" required></div><div class="dialog-actions"><button class="text-button" type="button" data-action="close-dialog">Zrušit</button><button class="action-button" type="submit">Vybrat soubor</button></div>`);
    } else if (action === 'choose-sync-file') chooseSyncFile();
    else if (action === 'sync-now') syncWatchedFile();
    else if (action === 'take-remote') loadWatchedFile();
  }
  if (lessonCard && !event.target.closest('button')) {
    const lesson = getLessonBySource(selectedDate, lessonCard.dataset.lesson);
    if (lesson) openLessonForm(lesson, Boolean(lesson.extra));
  }
});

document.querySelector('.bottom-nav').addEventListener('click', (event) => {
  const item = event.target.closest('[data-screen]');
  if (!item) return;
  screen = item.dataset.screen;
  render();
  main.focus({ preventScroll: true });
});

document.querySelector('#today-shortcut').addEventListener('click', () => {
  screen = 'schedule';
  selectedDate = dateISO(new Date());
  weekStart = mondayOf(parseDate(selectedDate));
  showHolidaySchedule = false;
  render();
});

dialogForm.addEventListener('submit', async (event) => {
  const formType = dialogForm.querySelector('[name="formType"]')?.value;
  if (formType === 'pair') {
    event.preventDefault();
    const code = new FormData(dialogForm).get('pairCode');
    const picker = document.createElement('input');
    picker.type = 'file';
    picker.accept = 'application/json,.json';
    picker.addEventListener('change', async () => {
      if (picker.files[0]) await importFile(picker.files[0], code);
    });
    dialog.close();
    picker.click();
    return;
  }
  handleFormSubmit(event);
});

document.querySelector('#dialog').addEventListener('click', (event) => {
  if (event.target === dialog) dialog.close();
});

main.addEventListener('change', async (event) => {
  if (!event.target.matches('#import-file')) return;
  const [file] = event.target.files;
  if (file && confirm('Import nahradí aktuální data. Pokračovat?')) await importFile(file);
  event.target.value = '';
});

dialogForm.addEventListener('change', (event) => {
  if (event.target.id !== 'lesson-slot') return;
  const bell = state.settings.bells.find((item) => item.slot === Number(event.target.value));
  if (!bell) return;
  dialogForm.querySelector('[name="start"]').value = bell.start;
  dialogForm.querySelector('[name="end"]').value = bell.end;
});

main.addEventListener('dragstart', (event) => {
  const source = event.target.closest('[data-drag-type]');
  if (!source || event.target.closest('[data-no-drag]')) return;
  dragSource = { type: source.dataset.dragType, id: source.dataset.dragId };
  source.classList.add('dragging');
  event.dataTransfer.effectAllowed = 'move';
});
main.addEventListener('dragend', (event) => event.target.closest('[data-drag-type]')?.classList.remove('dragging'));
main.addEventListener('dragover', (event) => {
  const target = event.target.closest('[data-drop-date],[data-drop-lesson]');
  if (target) {
    event.preventDefault();
    target.classList.add('drop-target');
  }
});
main.addEventListener('dragleave', (event) => event.target.closest('[data-drop-date],[data-drop-lesson]')?.classList.remove('drop-target'));
main.addEventListener('drop', (event) => {
  event.preventDefault();
  const target = event.target.closest('[data-drop-date],[data-drop-lesson]');
  document.querySelectorAll('.drop-target').forEach((item) => item.classList.remove('drop-target'));
  applyDrop(target);
});
dialogContent.addEventListener('dragstart', (event) => {
  const row = event.target.closest('[data-default-row]');
  if (!row) return;
  dragSource = { type: 'default-row', id: row.dataset.defaultRow };
  event.dataTransfer.effectAllowed = 'move';
});
dialogContent.addEventListener('dragover', (event) => {
  if (event.target.closest('[data-default-row]')) event.preventDefault();
});
dialogContent.addEventListener('drop', (event) => {
  const row = event.target.closest('[data-default-row]');
  if (!row || dragSource?.type !== 'default-row') return;
  event.preventDefault();
  swapDefaultRows(dragSource.id, row.dataset.defaultRow);
  dragSource = null;
});
document.addEventListener('pointerdown', (event) => {
  const source = event.target.closest('[data-drag-type]');
  const scheduleHandle = event.target.closest('[data-default-drag]');
  const scheduleRow = scheduleHandle?.closest('[data-default-row]');
  if (event.target.closest('[data-no-drag]')) return;
  if (source) pointerStart = { x: event.clientX, y: event.clientY, type: source.dataset.dragType, id: source.dataset.dragId };
  else if (scheduleRow) pointerStart = { x: event.clientX, y: event.clientY, type: 'default-row', id: scheduleRow.dataset.defaultRow };
  else return;
  movedByPointer = false;
});
document.addEventListener('pointermove', (event) => {
  if (!pointerStart || movedByPointer) return;
  if (Math.hypot(event.clientX - pointerStart.x, event.clientY - pointerStart.y) > 12) {
    movedByPointer = true;
    dragSource = { type: pointerStart.type, id: pointerStart.id };
  }
});
document.addEventListener('pointerup', (event) => {
  if (pointerStart && movedByPointer) {
    if (pointerStart.type === 'default-row') {
      const target = document.elementFromPoint(event.clientX, event.clientY)?.closest('[data-default-row]');
      if (target) swapDefaultRows(pointerStart.id, target.dataset.defaultRow);
    } else {
      const target = document.elementFromPoint(event.clientX, event.clientY)?.closest('[data-drop-date],[data-drop-lesson]');
      applyDrop(target);
    }
    setTimeout(() => { movedByPointer = false; }, 0);
  }
  pointerStart = null;
});
main.addEventListener('keydown', (event) => {
  if ((event.key === 'Enter' || event.key === ' ') && event.target.matches('[data-lesson]')) {
    event.preventDefault();
    const lesson = getLessonBySource(selectedDate, event.target.dataset.lesson);
    if (lesson) openLessonForm(lesson, false);
  }
});

async function start() {
  await load();
  render();
  notificationTimer = setInterval(checkNotifications, 30_000);
  checkNotifications();
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('./sw.js').catch(() => {});
}

start();
