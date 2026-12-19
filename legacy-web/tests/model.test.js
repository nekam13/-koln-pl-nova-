import test from 'node:test';
import assert from 'node:assert/strict';
import { attachExams, createDemoState, currentGrades, getScheduleForDate, gradeNumber, isValidBackup, normalizeState, subjectColor, weightedAverage } from '../src/model.js';

test('převádí mínusovou známku na půl stupně navíc', () => {
  assert.equal(gradeNumber('2-'), 2.5);
  assert.equal(weightedAverage([{ value: '1-', weight: 2 }, { value: '3', weight: 2 }]), 2.25);
  assert.equal(weightedAverage([]), null);
});

test('barvy předmětu jsou deterministické a obsahují kontrastní variantu', () => {
  assert.deepEqual(subjectColor('Matematika'), subjectColor('Matematika'));
  assert.notDeepEqual(subjectColor('Matematika'), subjectColor('Dějepis'));
  assert.ok(subjectColor('Matematika').foreground);
});

test('výsledný rozvrh skládá suplování, volno a volitelnou hodinu', () => {
  const state = createDemoState();
  state.schedule.push({ id: 'monday-extra-target', weekday: 1, start: '11:00', end: '11:45', slot: 6, subjectId: 'mat' });
  state.exceptions.push({ date: '2026-03-02', lessons: [
    { sourceId: 'monday-extra-target', teacher: 'Zástup', room: '301' },
    { id: 'extra-1', extra: true, subjectId: 'inf', start: '12:00', end: '12:45' },
  ] });
  const result = getScheduleForDate(state, '2026-03-02');
  assert.equal(result.lessons.find((lesson) => lesson.id === 'monday-extra-target').teacher, 'Zástup');
  assert.ok(result.lessons.some((lesson) => lesson.id === 'extra-1'));
  state.holidays.push({ from: '2026-03-02', to: '2026-03-05', name: 'Jarní prázdniny' });
  assert.equal(getScheduleForDate(state, '2026-03-02').holiday.name, 'Jarní prázdniny');
  assert.equal(getScheduleForDate(state, '2026-03-02').lessons.length, 0);
});

test('odpadlá hodina zůstává viditelná a písemka se naváže na jinou dostupnou hodinu', () => {
  const state = createDemoState();
  const date = '2026-03-02';
  const lesson = state.schedule.find((item) => item.weekday === 1);
  state.exceptions.push({ date, lessons: [{ sourceId: lesson.id, dropped: true }] });
  state.exams.push({ id: 'test-1', subjectId: lesson.subjectId, date, title: 'Kontrola', lessonId: lesson.id });
  assert.equal(getScheduleForDate(state, date).lessons.find((item) => item.sourceId === lesson.id).dropped, true);
  const attached = attachExams(state, date).find((exam) => exam.id === 'test-1').lesson;
  assert.ok(attached);
  assert.notEqual(attached.sourceId, lesson.id);
  assert.equal(attached.dropped, undefined);
});

test('písemky se připojí k hodině stejného předmětu a záloha se ověří', () => {
  const state = createDemoState();
  const { date } = state.exams[0];
  assert.ok(attachExams(state, date)[0].lesson);
  assert.equal(isValidBackup(state), true);
  assert.equal(isValidBackup({ subjects: [] }), false);
  assert.equal(isValidBackup({ ...state, settings: 'neplatné' }), false);
  assert.equal(isValidBackup({ ...state, exams: [{ ...state.exams[0], date: '2026-99-99' }] }), false);
  assert.equal(isValidBackup({ ...state, schedule: [{ ...state.schedule[0], slot: '<img src=x>' }] }), false);
});


test('hvězdička se do průměru nezapočítává a prázdné známky vracejí null', () => {
  assert.equal(weightedAverage([{ value: '1', weight: 1, star: true }]), null);
  assert.equal(weightedAverage([{ value: '1', weight: 1, star: true }, { value: '3', weight: 1 }]), 3);
});

test('aktuální pololetí filtruje známky a normalizace doplní periodId', () => {
  const state = normalizeState({
    ...createDemoState(),
    grades: [
      { id: 'a', subjectId: 'mat', value: '1', weight: 1, date: '2026-03-02', periodId: '2025/2026-1' },
      { id: 'b', subjectId: 'mat', value: '5', weight: 1, date: '2026-03-03', periodId: '2025/2026-2' },
    ],
    settings: { ...createDemoState().settings, schoolYear: '2025/2026', semester: 2 },
  });
  assert.deepEqual(currentGrades(state).map((grade) => grade.id), ['b']);
  const legacy = normalizeState({
    ...createDemoState(),
    settings: { ...createDemoState().settings, schoolYear: '2025/2026', semester: 1 },
    grades: [{ id: 'c', subjectId: 'mat', value: '2', weight: 1, date: '2026-03-02' }],
  });
  assert.equal(legacy.grades[0].periodId, '2025/2026-1');
});

test('nultá hodina, svátky a nové kolekce projdou validací zálohy', () => {
  const state = createDemoState();
  state.schedule.push({ id: 'h0', weekday: 1, slot: 0, subjectId: 'mat', teacher: 'Nováková', room: '204', start: '07:00', end: '07:45' });
  state.holidays.push({ name: 'Den vzniku samostatného československého státu', from: '2026-10-28', to: '2026-10-28', source: 'calendar' });
  state.activities.push({ id: 'act-1', name: 'Kroužek', weekday: 1, start: '17:00', end: '18:00', icon: 'CLUB', date: '' });
  state.homework.push({ id: 'hw-1', title: 'Úkol', subjectId: 'mat', date: '2026-03-02', periodId: '2025/2026-1' });
  state.attendance.push({ id: 'att-1', date: '2026-03-02', subjectId: 'mat', status: 'ABSENT', schoolYear: '2025/2026' });
  state.reportGrades.push({ id: 'rep-1', subjectId: 'mat', semester: 1, value: '1', schoolYear: '2025/2026' });
  state.settings.region = 'JHM';
  state.settings.attendance = { enabled: true, scope: 'SCHOOL_YEAR', thresholdPercent: 20 };
  assert.equal(isValidBackup(state), true);
  assert.equal(getScheduleForDate(state, '2026-03-02').lessons.some((lesson) => lesson.slot === 0), true);
  assert.equal(getScheduleForDate(state, '2026-03-02').lessons.some((lesson) => lesson.name === 'Kroužek'), false);
});
