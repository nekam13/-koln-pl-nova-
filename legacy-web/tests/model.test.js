import test from 'node:test';
import assert from 'node:assert/strict';
import { attachExams, createDemoState, getScheduleForDate, gradeNumber, isValidBackup, subjectColor, weightedAverage } from '../src/model.js';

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

test('odpadlá hodina zůstává viditelná, ale písemka se na ni nenaváže', () => {
  const state = createDemoState();
  const date = '2026-03-02';
  const lesson = state.schedule.find((item) => item.weekday === 1);
  state.exceptions.push({ date, lessons: [{ sourceId: lesson.id, dropped: true }] });
  state.exams.push({ id: 'test-1', subjectId: lesson.subjectId, date, title: 'Kontrola', lessonId: lesson.id });
  assert.equal(getScheduleForDate(state, date).lessons.find((item) => item.sourceId === lesson.id).dropped, true);
  assert.equal(attachExams(state, date).find((exam) => exam.id === 'test-1').lesson, null);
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
