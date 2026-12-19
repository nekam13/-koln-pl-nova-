export const gradeValues = ['1', '1-', '2', '2-', '3', '3-', '4', '4-', '5'];

export function gradeNumber(value) {
  const parsed = Number.parseInt(value, 10);
  return parsed + (value.endsWith('-') ? 0.5 : 0);
}

export function weightedAverage(grades) {
  const counted = grades.filter((grade) => !grade.star);
  if (!counted.length) return null;
  const weight = counted.reduce((sum, grade) => sum + Number(grade.weight), 0);
  if (!weight) return null;
  const total = counted.reduce((sum, grade) => sum + gradeNumber(grade.value) * grade.weight, 0);
  return Math.round((total / weight) * 100) / 100;
}

export function isISODate(date) {
  if (typeof date !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(date)) return false;
  const parsed = new Date(`${date}T00:00:00.000Z`);
  return Number.isFinite(parsed.getTime()) && parsed.toISOString().slice(0, 10) === date;
}

export function isTime(time) {
  return typeof time === 'string' && /^([01]\d|2[0-3]):[0-5]\d$/.test(time);
}

export function periodIdFor(settings) {
  const semester = Number(settings?.semester) === 2 ? 2 : 1;
  return `${settings?.schoolYear || ''}-${semester}`;
}

export function schoolYearEnd(date = new Date()) {
  const year = date.getFullYear() + (date.getMonth() >= 6 ? 1 : 0);
  return `${year}-06-30`;
}

export function normalizeSettings(settings = {}) {
  const end = isISODate(settings.schoolYearEnd) ? settings.schoolYearEnd : schoolYearEnd();
  const year = /^\d{4}\/\d{4}$/.test(settings.schoolYear || '')
    ? settings.schoolYear
    : `${Number(end.slice(0, 4)) - 1}/${end.slice(0, 4)}`;
  return {
    ...settings,
    schoolYearEnd: end,
    schoolYear: year,
    semester: Number(settings.semester) === 2 ? 2 : 1,
    semesterBreak: isISODate(settings.semesterBreak) ? settings.semesterBreak : `${end.slice(0, 4)}-01-31`,
    bells: Array.isArray(settings.bells) ? settings.bells : [],
    notifications: {
      enabled: Boolean(settings.notifications?.enabled),
      lessonLead: Number.isFinite(Number(settings.notifications?.lessonLead)) ? Number(settings.notifications.lessonLead) : 5,
      testReminderHour: Number.isFinite(Number(settings.notifications?.testReminderHour)) ? Number(settings.notifications.testReminderHour) : 18,
    },
    attendance: {
      enabled: Boolean(settings.attendance?.enabled),
      scope: settings.attendance?.scope === 'SCHOOL_YEAR' ? 'SCHOOL_YEAR' : 'SEMESTER',
      thresholdPercent: Math.min(100, Math.max(0, Number(settings.attendance?.thresholdPercent ?? 25))),
    },
    region: typeof settings.region === 'string' ? settings.region : '',
    springTurnus: Math.min(6, Math.max(0, Number(settings.springTurnus ?? 0))),
  };
}

export function normalizeState(value) {
  const state = {
    ...value,
    version: 1,
    subjects: Array.isArray(value?.subjects) ? value.subjects : [],
    schedule: Array.isArray(value?.schedule) ? value.schedule : [],
    exceptions: Array.isArray(value?.exceptions) ? value.exceptions : [],
    holidays: Array.isArray(value?.holidays) ? value.holidays : [],
    grades: Array.isArray(value?.grades) ? value.grades : [],
    exams: Array.isArray(value?.exams) ? value.exams : [],
    homework: Array.isArray(value?.homework) ? value.homework : [],
    attendance: Array.isArray(value?.attendance) ? value.attendance : [],
    reportGrades: Array.isArray(value?.reportGrades) ? value.reportGrades : [],
    activities: Array.isArray(value?.activities) ? value.activities : [],
    settings: normalizeSettings(value?.settings),
  };
  const period = periodIdFor(state.settings);
  state.grades = state.grades.map((grade) => ({ ...grade, periodId: grade.periodId || period }));
  state.exams = state.exams.map((exam) => ({ ...exam, periodId: exam.periodId || period }));
  state.homework = state.homework.map((homework) => ({ ...homework, periodId: homework.periodId || period }));
  state.attendance = state.attendance.map((record) => ({
    ...record,
    schoolYear: record.schoolYear || state.settings.schoolYear,
  }));
  state.reportGrades = state.reportGrades.map((grade) => ({
    ...grade,
    schoolYear: grade.schoolYear || state.settings.schoolYear,
  }));
  return state;
}

export function currentGrades(state) {
  const period = periodIdFor(state.settings);
  return state.grades.filter((grade) => !grade.periodId || grade.periodId === period);
}

export function currentExams(state) {
  const period = periodIdFor(state.settings);
  return state.exams.filter((exam) => !exam.periodId || exam.periodId === period);
}

export function currentHomework(state) {
  const period = periodIdFor(state.settings);
  return state.homework.filter((homework) => !homework.periodId || homework.periodId === period);
}

export function currentAttendance(state) {
  return state.attendance.filter((record) => !record.schoolYear || record.schoolYear === state.settings.schoolYear);
}

export function currentReportGrades(state) {
  return state.reportGrades.filter((grade) => !grade.schoolYear || grade.schoolYear === state.settings.schoolYear);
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
        start: `${String(8 + index).padStart(2, '0')}:00`,
        end: `${String(8 + index).padStart(2, '0')}:45`,
      });
    });
  }
  const today = new Date();
  const end = schoolYearEnd(today);
  const schoolYear = `${Number(end.slice(0, 4)) - 1}/${end.slice(0, 4)}`;
  const periodId = `${schoolYear}-1`;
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
      { id: id(), subjectId: 'mat', value: '2', weight: 3, star: false, date: iso(today), periodId },
      { id: id(), subjectId: 'mat', value: '1-', weight: 2, star: true, date: iso(today), periodId },
      { id: id(), subjectId: 'ces', value: '2-', weight: 2, star: false, date: iso(today), periodId },
      { id: id(), subjectId: 'ang', value: '1', weight: 1, star: false, date: iso(today), periodId },
    ],
    exams: [{
      id: id(), title: 'Písemka z matematiky', description: 'Kapitola: lineární rovnice',
      subjectId: 'mat', date: examDay, lessonId: subjectLesson?.id ?? null, gradeId: null, periodId,
    }],
    homework: [{
      id: id(), title: 'Připravit prezentaci', description: 'Téma: česká literatura 20. století',
      subjectId: 'ces', date: iso(new Date(today.getFullYear(), today.getMonth(), today.getDate() + 2)),
      lessonId: null, done: false, periodId,
    }],
    attendance: [],
    reportGrades: [],
    activities: [{
      id: id(), name: 'Fotbal', weekday: 3, start: '17:00', end: '18:30',
      place: 'Hřiště', note: 'Trénink', color: 140, icon: 'SPORT', date: '',
    }],
    settings: {
      schoolYearEnd: end,
      schoolYear,
      semester: 1,
      semesterBreak: `${end.slice(0, 4)}-01-31`,
      bells: Array.from({ length: 10 }, (_, index) => ({
        slot: index, start: `${String(7 + index).padStart(2, '0')}:00`, end: `${String(7 + index).padStart(2, '0')}:45`,
      })),
      notifications: { enabled: false, lessonLead: 5, testReminderHour: 18 },
      attendance: { enabled: false, scope: 'SEMESTER', thresholdPercent: 25 },
      region: '',
      springTurnus: 0,
    },
  };
}

export function getScheduleForDate(state, date) {
  const day = new Date(`${date}T12:00:00`).getDay();
  const weekday = day === 0 ? 7 : day;
  const holiday = state.holidays
    .filter((item) => item.from <= date && item.to >= date)
    .sort((first, second) => Number(!first.name.includes('prázdnin')) - Number(!second.name.includes('prázdnin')))[0];
  if (holiday) return { holiday, lessons: [] };
  if (weekday > 5) return { holiday: null, lessons: [] };

  const lessons = state.schedule
    .filter((lesson) => lesson.weekday === weekday)
    .map((lesson) => ({ ...lesson, sourceId: lesson.id, changed: false }));
  const exception = state.exceptions.find((item) => item.date === date);
  for (const change of exception?.lessons ?? []) {
    if (change.extra) {
      lessons.push({
        ...change,
        id: change.id,
        sourceId: change.id,
        slot: change.slot ?? 0,
        start: change.start ?? '',
        end: change.end ?? '',
        changed: true,
      });
      continue;
    }
    const target = lessons.find((lesson) => lesson.id === change.sourceId);
    if (!target) continue;
    if (change.dropped) target.dropped = true;
    Object.assign(target, change, { sourceId: change.sourceId, changed: true });
  }
  return { holiday: null, lessons: lessons.sort((a, b) => a.start.localeCompare(b.start)) };
}

export function attachExams(state, date) {
  const schedule = getScheduleForDate(state, date).lessons.filter((lesson) => !lesson.dropped);
  const period = periodIdFor(state.settings);
  return state.exams
    .filter((exam) => exam.date === date && !exam.gradeId && (!exam.periodId || exam.periodId === period))
    .map((exam) => {
      const selected = exam.lessonId
        ? schedule.find((lesson) => lesson.id === exam.lessonId || lesson.sourceId === exam.lessonId)
        : null;
      return {
        ...exam,
        lesson: selected ?? schedule.find((lesson) => lesson.subjectId === exam.subjectId) ?? null,
      };
    });
}

export function isValidBackup(value) {
  if (!value || value.version !== 1) return false;
  const requiredArrays = ['subjects', 'schedule', 'grades', 'exams', 'holidays', 'exceptions'];
  if (!requiredArrays.every((key) => Array.isArray(value[key]))) return false;
  if (!value.settings || typeof value.settings !== 'object' || !Array.isArray(value.settings.bells)) return false;
  if (!value.settings.notifications || typeof value.settings.notifications !== 'object') return false;

  const optionalArray = (key) => value[key] === undefined || Array.isArray(value[key]);
  if (!optionalArray('homework') || !optionalArray('attendance') || !optionalArray('reportGrades') || !optionalArray('activities')) return false;

  const unique = (items, key) => new Set(items.map(key)).size === items.length;
  if (!unique(value.subjects, (item) => item?.id)) return false;
  if (!unique(value.schedule, (item) => item?.id)) return false;

  const validSubjects = value.subjects.every((item) =>
    item && typeof item.id === 'string' && typeof item.name === 'string' && typeof item.abbr === 'string');
  const validSchedule = value.schedule.every((item) =>
    item && typeof item.id === 'string' && Number.isInteger(item.weekday) && item.weekday >= 1 && item.weekday <= 5 &&
    Number.isInteger(item.slot) && item.slot >= 0 && item.slot <= 9 && typeof item.subjectId === 'string' &&
    isTime(item.start) && isTime(item.end) && item.start < item.end);
  const validGrades = value.grades.every((item) =>
    item && typeof item.id === 'string' && typeof item.subjectId === 'string' && gradeValues.includes(item.value) &&
    Number.isInteger(Number(item.weight)) && Number(item.weight) >= 1 && Number(item.weight) <= 10 &&
    (item.star === undefined || typeof item.star === 'boolean') &&
    (item.periodId === undefined || typeof item.periodId === 'string'));
  const validExams = value.exams.every((item) =>
    item && typeof item.id === 'string' && isISODate(item.date) && typeof item.subjectId === 'string' &&
    typeof item.title === 'string' && (item.gradeId === undefined || item.gradeId === null || typeof item.gradeId === 'string') &&
    (item.periodId === undefined || typeof item.periodId === 'string'));
  const validHolidays = value.holidays.every((item) =>
    item && typeof item.name === 'string' && isISODate(item.from) && isISODate(item.to) && item.from <= item.to &&
    (item.source === undefined || typeof item.source === 'string'));
  const validExceptions = value.exceptions.every((item) =>
    item && isISODate(item.date) && Array.isArray(item.lessons) && item.lessons.every((lesson) =>
      lesson && (lesson.extra ? typeof lesson.id === 'string' : typeof lesson.sourceId === 'string') &&
      (lesson.slot === undefined || (Number.isInteger(lesson.slot) && lesson.slot >= 0 && lesson.slot <= 9)) &&
      (lesson.start === undefined || lesson.start === null || isTime(lesson.start)) &&
      (lesson.end === undefined || lesson.end === null || isTime(lesson.end)) &&
      (lesson.dropped === undefined || typeof lesson.dropped === 'boolean')));
  const validHomework = (value.homework ?? []).every((item) =>
    item && typeof item.id === 'string' && typeof item.subjectId === 'string' && typeof item.title === 'string' &&
    isISODate(item.date) && (item.periodId === undefined || typeof item.periodId === 'string'));
  const validAttendance = (value.attendance ?? []).every((item) =>
    item && typeof item.id === 'string' && isISODate(item.date) && typeof item.subjectId === 'string' &&
    ['PRESENT', 'ABSENT', 'LATE', 'EARLY'].includes(item.status ?? 'ABSENT') &&
    (item.schoolYear === undefined || typeof item.schoolYear === 'string'));
  const validReportGrades = (value.reportGrades ?? []).every((item) =>
    item && typeof item.id === 'string' && typeof item.subjectId === 'string' && [1, 2].includes(Number(item.semester)) &&
    gradeValues.includes(item.value) && (item.schoolYear === undefined || typeof item.schoolYear === 'string'));
  const validActivities = (value.activities ?? []).every((item) =>
    item && typeof item.id === 'string' && typeof item.name === 'string' && Number.isInteger(item.weekday) &&
    item.weekday >= 1 && item.weekday <= 7 && isTime(item.start) && isTime(item.end) && item.start < item.end &&
    ['SPORT', 'MUSIC', 'ART', 'CLUB', 'SCHOOL', 'OTHER'].includes(item.icon ?? 'SPORT') &&
    (item.date === undefined || item.date === '' || isISODate(item.date)));

  const settings = value.settings;
  const validBells = settings.bells.every((bell) =>
    bell && Number.isInteger(bell.slot) && bell.slot >= 0 && bell.slot <= 9 && isTime(bell.start) && isTime(bell.end) && bell.start < bell.end);
  const validSchoolYear = settings.schoolYear === undefined || settings.schoolYear === '' || /^\d{4}\/\d{4}$/.test(settings.schoolYear);
  const validSemester = settings.semester === undefined || [1, 2].includes(Number(settings.semester));
  const validBreak = settings.semesterBreak === undefined || settings.semesterBreak === '' || isISODate(settings.semesterBreak);
  const validAttendanceSettings = settings.attendance === undefined || (
    typeof settings.attendance === 'object' &&
    (settings.attendance.scope === undefined || ['SEMESTER', 'SCHOOL_YEAR'].includes(settings.attendance.scope)) &&
    (settings.attendance.thresholdPercent === undefined ||
      (Number(settings.attendance.thresholdPercent) >= 0 && Number(settings.attendance.thresholdPercent) <= 100)));
  const validRegion = settings.region === undefined || typeof settings.region === 'string';
  const validTurnus = settings.springTurnus === undefined ||
    (Number.isInteger(settings.springTurnus) && settings.springTurnus >= 0 && settings.springTurnus <= 6);

  return validSubjects && validSchedule && validGrades && validExams && validHolidays && validExceptions &&
    validHomework && validAttendance && validReportGrades && validActivities && validBells && isISODate(settings.schoolYearEnd) &&
    typeof settings.notifications.enabled === 'boolean' && validSchoolYear && validSemester && validBreak &&
    validAttendanceSettings && validRegion && validTurnus;
}
