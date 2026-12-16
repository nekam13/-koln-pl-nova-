export const gradeValues = ['1', '1-', '2', '2-', '3', '3-', '4', '4-', '5'];

export function gradeNumber(value) {
  const parsed = Number.parseInt(value, 10);
  return parsed + (value.endsWith('-') ? 0.5 : 0);
}

export function weightedAverage(grades) {
  if (!grades.length) return null;
  const weight = grades.reduce((sum, grade) => sum + Number(grade.weight), 0);
  if (!weight) return null;
  const total = grades.reduce((sum, grade) => sum + gradeNumber(grade.value) * grade.weight, 0);
  return Math.round((total / weight) * 100) / 100;
}

export function subjectColor(name) {
  let hash = 5381;
  for (const char of name) hash = ((hash * 33) ^ char.charCodeAt(0)) >>> 0;
  const hue = hash % 360;
  return { background: `hsl(${hue} 58% 90%)`, foreground: `hsl(${hue} 52% 28%)` };
}

const id = () => crypto.randomUUID();

export function createDemoState() {
  const subjects = [
    { id: 'mat', name: 'Matematika', abbr: 'M' },
    { id: 'ces', name: 'Český jazyk', abbr: 'ČJ' },
    { id: 'ang', name: 'Anglický jazyk', abbr: 'AJ' },
    { id: 'inf', name: 'Informatika', abbr: 'INF' },
    { id: 'dej', name: 'Dějepis', abbr: 'D' },
    { id: 'fyz', name: 'Fyzika', abbr: 'F' },
  ];
  const schedule = [];
  const lessons = [
    ['mat', 'Nováková', '204'], ['ces', 'Svoboda', '108'], ['ang', 'Dvořák', '305'],
    ['inf', 'Král', 'PC 2'], ['fyz', 'Beneš', '212'], ['dej', 'Černá', '107'],
  ];
  for (let weekday = 1; weekday <= 5; weekday += 1) {
    const todaysLessons = weekday === 1 ? [0, 1, 2, 3, 0] :
      weekday === 2 ? [2, 0, 4, 1, 5] :
        weekday === 3 ? [1, 3, 0, 4, 2] :
          weekday === 4 ? [0, 4, 2, 3, 5] : [5, 1, 0, 2];
    todaysLessons.forEach((lessonIndex, index) => {
      const [subjectId, teacher, room] = lessons[lessonIndex];
      schedule.push({
        id: `d-${weekday}-${index}`, weekday, slot: index + 1, subjectId, teacher, room,
        start: `${String(7 + index).padStart(2, '0')}:${index ? '00' : '10'}`,
        end: `${String(7 + index).padStart(2, '0')}:${index ? '45' : '55'}`,
      });
    });
  }
  const today = new Date();
  const examDate = new Date(today);
  examDate.setDate(today.getDate() + ((8 - today.getDay()) % 7 || 2));
  const iso = (date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
  const examDay = iso(examDate);
  const subjectLesson = schedule.find((lesson) => lesson.subjectId === 'mat' && lesson.weekday === (examDate.getDay() || 7));
  const exceptionDate = new Date(today);
  while (exceptionDate.getDay() === 0 || exceptionDate.getDay() === 6) exceptionDate.setDate(exceptionDate.getDate() + 1);
  const exceptionISO = iso(exceptionDate);
  const exceptionLesson = schedule.find((lesson) => lesson.subjectId === 'inf' && lesson.weekday === (exceptionDate.getDay() || 7));
  return {
    version: 1,
    subjects,
    schedule,
    exceptions: exceptionLesson ? [{
      date: exceptionISO,
      lessons: [{ sourceId: exceptionLesson.id, teacher: 'Novotný', room: 'Laboratoř', note: 'Praktické cvičení' }],
    }] : [],
    holidays: [],
    grades: [
      { id: id(), subjectId: 'mat', value: '2', weight: 3, star: false, date: iso(today) },
      { id: id(), subjectId: 'mat', value: '1-', weight: 2, star: true, date: iso(today) },
      { id: id(), subjectId: 'ces', value: '2-', weight: 2, star: false, date: iso(today) },
      { id: id(), subjectId: 'ang', value: '1', weight: 1, star: false, date: iso(today) },
    ],
    exams: [{
      id: id(), title: 'Písemka z matematiky', description: 'Kapitola: lineární rovnice',
      subjectId: 'mat', date: examDay, lessonId: subjectLesson?.id ?? null,
    }],
    settings: {
      schoolYearEnd: `${today.getFullYear()}-06-30`,
      bells: Array.from({ length: 9 }, (_, index) => ({
        slot: index, start: `${String(7 + index).padStart(2, '0')}:00`, end: `${String(7 + index).padStart(2, '0')}:45`,
      })),
      notifications: { enabled: false, lessonLead: 5, testReminderHour: 18 },
    },
  };
}

export function getScheduleForDate(state, date) {
  const day = new Date(`${date}T12:00:00`).getDay();
  const weekday = day === 0 ? 7 : day;
  const holiday = state.holidays.find((item) => item.from <= date && item.to >= date);
  if (holiday) return { holiday, lessons: [] };
  if (weekday > 5) return { holiday: null, lessons: [] };

  const lessons = state.schedule
    .filter((lesson) => lesson.weekday === weekday)
    .map((lesson) => ({ ...lesson, sourceId: lesson.id, changed: false }));
  const exception = state.exceptions.find((item) => item.date === date);
  for (const change of exception?.lessons ?? []) {
    if (change.extra) {
      lessons.push({ ...change, changed: true });
      continue;
    }
    const target = lessons.find((lesson) => lesson.id === change.sourceId);
    if (!target) continue;
    if (change.dropped) target.dropped = true;
    Object.assign(target, change, { sourceId: change.sourceId, changed: true });
  }
  return { holiday: null, lessons: lessons.filter((lesson) => !lesson.dropped).sort((a, b) => a.start.localeCompare(b.start)) };
}

export function attachExams(state, date) {
  const schedule = getScheduleForDate(state, date).lessons;
  return state.exams
    .filter((exam) => exam.date === date && !exam.gradeId)
    .map((exam) => ({
      ...exam,
      lesson: schedule.find((lesson) => lesson.id === exam.lessonId || lesson.sourceId === exam.lessonId || lesson.subjectId === exam.subjectId) ?? null,
    }));
}

export function isValidBackup(value) {
  return Boolean(value && value.version === 1 && Array.isArray(value.subjects) &&
    Array.isArray(value.schedule) && Array.isArray(value.grades) && Array.isArray(value.exams) &&
    Array.isArray(value.holidays) && Array.isArray(value.exceptions) && value.settings);
}
