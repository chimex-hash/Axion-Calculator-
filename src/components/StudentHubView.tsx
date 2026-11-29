import React, { useEffect, useMemo, useRef, useState } from 'react';
import { GraduationCap, Plus, Sigma, Trash2 } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import {
  calculateGpa,
  defaultStarterCourses,
  formatCompactNumber,
  gradePoints,
  gradesForScale,
  normalizeGradeForScale,
  solveQuadratic,
  solveStatistics,
  type CourseEntry,
  type GpaScale,
} from '../engine/studentHubEngine';
import { usePersistentState } from '../hooks/usePersistentState';

interface StudentHubViewProps {
  isSplitPane: boolean;
}

type HubTab = 'cgpa' | 'solvers';
type SolverSubTab = 'quadratic' | 'statistics';

function useAnimatedNumber(target: number, durationMs = 220): number {
  const [display, setDisplay] = useState(target);
  const currentRef = useRef(target);

  useEffect(() => {
    const start = currentRef.current;
    if (Math.abs(target - start) < 0.0001) {
      currentRef.current = target;
      setDisplay(target);
      return;
    }
    let rafId = 0;
    const startTime = performance.now();
    const step = (now: number) => {
      const t = Math.min(1, (now - startTime) / durationMs);
      const eased = 1 - Math.pow(1 - t, 3);
      const val = start + (target - start) * eased;
      currentRef.current = val;
      setDisplay(val);
      if (t < 1) {
        rafId = requestAnimationFrame(step);
      } else {
        currentRef.current = target;
      }
    };
    rafId = requestAnimationFrame(step);
    return () => cancelAnimationFrame(rafId);
  }, [target, durationMs]);

  return display;
}

export const StudentHubView: React.FC<StudentHubViewProps> = ({ isSplitPane }) => {
  const [activeTab, setActiveTab] = useState<HubTab>('cgpa');
  const [solverSubTab, setSolverSubTab] = useState<SolverSubTab>('quadratic');

  // Persisted CGPA state
  const [gpaScale, setGpaScale] = usePersistentState<GpaScale>('axion_gpa_scale', '5.0');
  const [courses, setCourses] = usePersistentState<CourseEntry[]>(
    'axion_gpa_courses',
    defaultStarterCourses()
  );

  // Step Solvers state
  const [aInput, setAInput] = useState('1');
  const [bInput, setBInput] = useState('-5');
  const [cInput, setCInput] = useState('6');
  const [statsInput, setStatsInput] = useState('12, 15, 18, 22, 23');

  const summary = useMemo(() => calculateGpa(courses, gpaScale), [courses, gpaScale]);
  const animatedGpa = useAnimatedNumber(summary.gpa);
  const availableGrades = useMemo(() => gradesForScale(gpaScale), [gpaScale]);

  const quadSolution = useMemo(
    () => solveQuadratic(aInput, bInput, cInput),
    [aInput, bInput, cInput]
  );
  const statsSolution = useMemo(() => solveStatistics(statsInput), [statsInput]);

  const handleScaleChange = (nextScale: GpaScale) => {
    setGpaScale(nextScale);
    setCourses((prev) =>
      prev.map((c) => ({
        ...c,
        grade: normalizeGradeForScale(c.grade, nextScale),
      }))
    );
  };

  const handleAddCourse = () => {
    setCourses((prev) => [
      ...prev,
      {
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
        code: `CRS ${prev.length + 1}`,
        units: '3',
        grade: 'A',
      },
    ]);
  };

  const handleUpdateCourse = (
    id: string,
    patch: Partial<Pick<CourseEntry, 'code' | 'units' | 'grade'>>
  ) => {
    setCourses((prev) =>
      prev.map((c) => {
        if (c.id !== id) return c;
        const nextUnits =
          patch.units !== undefined
            ? patch.units.replace(/[^0-9.]/g, '')
            : c.units;
        const nextGrade =
          patch.grade !== undefined
            ? normalizeGradeForScale(patch.grade, gpaScale)
            : c.grade;
        return {
          ...c,
          code: patch.code ?? c.code,
          units: nextUnits,
          grade: nextGrade,
        };
      })
    );
  };

  const handleDeleteCourse = (id: string) => {
    setCourses((prev) => prev.filter((c) => c.id !== id));
  };

  const cgpaSummaryPanel = (
    <div className="flex flex-col gap-2.5">
      <div
        data-testid="cgpa-summary-card"
        className="rounded-[20px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-4"
      >
        <div className="flex items-start justify-between gap-3">
          <div>
            <p className="text-[11px] font-semibold tracking-wider text-slate-500 dark:text-slate-400 uppercase">
              Cumulative GPA
            </p>
            <p
              data-testid="cgpa-value"
              className="font-tnum text-3xl font-bold text-[#007C91] dark:text-[#00E5FF] mt-0.5"
            >
              {animatedGpa.toFixed(2)}{' '}
              <span className="text-base font-medium text-slate-500 dark:text-slate-400">
                / {gpaScale === '5.0' ? '5.00' : '4.00'}
              </span>
            </p>
          </div>

          <div className="flex items-center gap-1.5" role="group" aria-label="GPA Scale">
            {(['5.0', '4.0'] as GpaScale[]).map((scale) => {
              const active = gpaScale === scale;
              return (
                <button
                  key={scale}
                  type="button"
                  data-testid={`scale-${scale}`}
                  onClick={() => handleScaleChange(scale)}
                  className={`px-3 py-1.5 rounded-xl border font-tnum text-xs font-bold transition-colors cursor-pointer ${
                    active
                      ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF]'
                      : 'bg-white dark:bg-[#141923] text-slate-600 dark:text-slate-300 border-[#DCE3EC] dark:border-[#232D3F]'
                  }`}
                >
                  {scale}
                </button>
              );
            })}
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2.5 mt-3">
          <div className="rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] px-3 py-2.5">
            <p className="text-[11px] text-slate-500 dark:text-slate-400">Total Units</p>
            <p
              data-testid="cgpa-total-units"
              className="font-tnum text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]"
            >
              {summary.formattedUnits}
            </p>
          </div>
          <div className="rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] px-3 py-2.5">
            <p className="text-[11px] text-slate-500 dark:text-slate-400">Quality Points</p>
            <p
              data-testid="cgpa-quality-points"
              className="font-tnum text-lg font-bold text-[#0F172A] dark:text-[#F1F5F9]"
            >
              {summary.formattedQualityPoints}
            </p>
          </div>
        </div>

        <p className="text-[11px] text-slate-500 dark:text-slate-400 mt-2.5 font-tnum">
          {gpaScale === '5.0'
            ? 'Scale: A=5  B=4  C=3  D=2  E=1  F=0'
            : 'Scale: A=4  B=3  C=2  D=1  F=0'}
        </p>
      </div>

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={handleAddCourse}
          data-testid="add-course-btn"
          className="flex-1 flex items-center justify-center gap-1.5 py-2.5 px-4 rounded-xl bg-[#E6F4F8] dark:bg-[#16222E] border border-[#007C91] dark:border-[#00E5FF] text-[#007C91] dark:text-[#00E5FF] text-sm font-semibold hover:opacity-90 transition-opacity cursor-pointer"
        >
          <Plus className="w-4 h-4" />
          <span>Add Course</span>
        </button>

        {courses.length > 0 && (
          <button
            type="button"
            onClick={() => setCourses([])}
            data-testid="clear-courses-btn"
            className="py-2.5 px-4 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-[#E11D48] dark:text-[#FB7185] text-sm font-medium cursor-pointer"
          >
            Clear
          </button>
        )}
      </div>
    </div>
  );

  const coursesListPanel = (
    <div className="flex flex-col gap-2.5 overflow-y-auto precision-scroll pr-0.5 pb-2">
      <AnimatePresence initial={false}>
        {courses.length === 0 ? (
          <motion.div
            key="empty-courses"
            initial={{ opacity: 0, y: 6 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -6 }}
            transition={{ duration: 0.18 }}
            className="rounded-2xl bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-6 text-center text-sm text-slate-500 dark:text-slate-400"
          >
            No courses added yet. Tap &ldquo;Add Course&rdquo; to begin calculating your GPA.
          </motion.div>
        ) : (
          courses.map((course) => {
            const uNum = Number.parseFloat(course.units) || 0;
            const pts = uNum * gradePoints(course.grade, gpaScale);
            return (
              <motion.div
                key={course.id}
                layout
                initial={{ opacity: 0, y: -8, scale: 0.98 }}
                animate={{ opacity: 1, y: 0, scale: 1 }}
                exit={{ opacity: 0, y: -8, scale: 0.96 }}
                transition={{ duration: 0.18, ease: 'easeOut' }}
                data-testid="course-row"
                className="rounded-2xl bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-3 flex flex-col gap-2.5"
              >
                <div className="flex items-center gap-2">
                  <input
                    type="text"
                    value={course.code}
                    onChange={(e) =>
                      handleUpdateCourse(course.id, { code: e.target.value })
                    }
                    placeholder="Course code"
                    aria-label="Course code or name"
                    className="flex-1 min-w-0 px-3 py-2 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
                  />
                  <input
                    type="text"
                    inputMode="decimal"
                    value={course.units}
                    onChange={(e) =>
                      handleUpdateCourse(course.id, { units: e.target.value })
                    }
                    placeholder="Units"
                    aria-label="Credit units"
                    className="w-20 px-3 py-2 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] font-tnum text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
                  />
                  <button
                    type="button"
                    onClick={() => handleDeleteCourse(course.id)}
                    aria-label={`Delete ${course.code || 'course'}`}
                    className="p-2 rounded-xl text-[#E11D48] dark:text-[#FB7185] hover:bg-rose-500/10 transition-colors cursor-pointer"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>

                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-1.5 flex-wrap">
                    {availableGrades.map((g) => {
                      const selected = course.grade.toUpperCase() === g;
                      return (
                        <button
                          key={g}
                          type="button"
                          onClick={() =>
                            handleUpdateCourse(course.id, { grade: g })
                          }
                          className={`px-2.5 py-1 rounded-lg border text-xs font-bold transition-colors cursor-pointer ${
                            selected
                              ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF]'
                              : 'bg-white dark:bg-[#141923] text-slate-600 dark:text-slate-300 border-[#DCE3EC] dark:border-[#232D3F]'
                          }`}
                        >
                          {g}
                        </button>
                      );
                    })}
                  </div>
                  <span className="font-tnum text-xs font-medium text-slate-500 dark:text-slate-400 shrink-0">
                    {formatCompactNumber(pts)} pts
                  </span>
                </div>
              </motion.div>
            );
          })
        )}
      </AnimatePresence>
    </div>
  );

  const solversInputPanel = (
    <div className="flex flex-col gap-2.5">
      <div className="grid grid-cols-2 gap-2">
        <button
          type="button"
          data-testid="solver-subtab-quadratic"
          onClick={() => setSolverSubTab('quadratic')}
          className={`py-2 px-3 rounded-xl border text-xs font-semibold transition-colors cursor-pointer ${
            solverSubTab === 'quadratic'
              ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF]'
              : 'bg-white dark:bg-[#141923] text-slate-600 dark:text-slate-300 border-[#DCE3EC] dark:border-[#232D3F]'
          }`}
        >
          Quadratic (ax²+bx+c)
        </button>
        <button
          type="button"
          data-testid="solver-subtab-stats"
          onClick={() => setSolverSubTab('statistics')}
          className={`py-2 px-3 rounded-xl border text-xs font-semibold transition-colors cursor-pointer ${
            solverSubTab === 'statistics'
              ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF]'
              : 'bg-white dark:bg-[#141923] text-slate-600 dark:text-slate-300 border-[#DCE3EC] dark:border-[#232D3F]'
          }`}
        >
          Quick Statistics
        </button>
      </div>

      <div className="rounded-[18px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-4 flex flex-col gap-3">
        {solverSubTab === 'quadratic' ? (
          <>
            <p className="text-sm font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
              Solve ax² + bx + c = 0
            </p>
            <div className="grid grid-cols-3 gap-2">
              {[
                { label: 'a', val: aInput, set: setAInput },
                { label: 'b', val: bInput, set: setBInput },
                { label: 'c', val: cInput, set: setCInput },
              ].map((field) => (
                <label key={field.label} className="flex flex-col gap-1">
                  <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
                    {field.label}
                  </span>
                  <input
                    type="text"
                    value={field.val}
                    onChange={(e) => field.set(e.target.value)}
                    aria-label={`Coefficient ${field.label}`}
                    data-testid={`quad-input-${field.label}`}
                    className="w-full px-3 py-2 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] font-tnum text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF]"
                  />
                </label>
              ))}
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => {
                  setAInput('1');
                  setBInput('-5');
                  setCInput('6');
                }}
                className="px-2.5 py-1 rounded-lg bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-xs text-slate-600 dark:text-slate-300 cursor-pointer"
              >
                Real Roots
              </button>
              <button
                type="button"
                onClick={() => {
                  setAInput('1');
                  setBInput('2');
                  setCInput('5');
                }}
                className="px-2.5 py-1 rounded-lg bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] text-xs text-slate-600 dark:text-slate-300 cursor-pointer"
              >
                Complex
              </button>
            </div>
          </>
        ) : (
          <>
            <p className="text-sm font-semibold text-[#0F172A] dark:text-[#F1F5F9]">
              Enter comma-separated numbers
            </p>
            <textarea
              rows={3}
              value={statsInput}
              onChange={(e) => setStatsInput(e.target.value)}
              placeholder="e.g. 12, 15, 18, 22, 23"
              aria-label="Statistics values"
              data-testid="stats-input"
              className="w-full px-3 py-2.5 rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] font-tnum text-sm text-[#0F172A] dark:text-[#F1F5F9] focus:outline-none focus:border-[#007C91] dark:focus:border-[#00E5FF] resize-none"
            />
          </>
        )}
      </div>
    </div>
  );

  const solversOutputPanel = (
    <div className="flex flex-col gap-2.5 overflow-y-auto precision-scroll pr-0.5 pb-2">
      <div className="rounded-[18px] bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-4 flex flex-col gap-3">
        {solverSubTab === 'quadratic' ? (
          !quadSolution.isValid ? (
            <p className="text-sm text-[#E11D48] dark:text-[#FB7185]">
              {quadSolution.errorMessage}
            </p>
          ) : (
            <>
              <div className="flex flex-col gap-1">
                <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
                  {quadSolution.natureLabel}
                </span>
                <span
                  data-testid="quad-discriminant"
                  className="font-tnum text-sm font-semibold text-slate-700 dark:text-slate-200"
                >
                  {quadSolution.discriminantLabel}
                </span>
                <p
                  data-testid="quad-roots"
                  className="font-tnum text-xl sm:text-2xl font-bold text-[#007C91] dark:text-[#00E5FF]"
                >
                  {quadSolution.rootsHeadline}
                </p>
              </div>
              <p className="text-[11px] font-semibold tracking-wider text-slate-500 dark:text-slate-400 uppercase">
                Step-by-Step Solution
              </p>
              <div className="flex flex-col gap-2">
                {quadSolution.steps.map((step, i) => (
                  <div
                    key={i}
                    className="rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] px-3 py-2 text-xs sm:text-sm text-[#0F172A] dark:text-[#F1F5F9] font-tnum"
                  >
                    {step}
                  </div>
                ))}
              </div>
            </>
          )
        ) : !statsSolution.isValid ? (
          <p className="text-sm text-[#E11D48] dark:text-[#FB7185]">
            {statsSolution.errorMessage}
          </p>
        ) : (
          <>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
              {[
                { label: 'Count (n)', value: String(statsSolution.count), tid: 'stats-count' },
                { label: 'Sum (Σx)', value: statsSolution.sum, tid: 'stats-sum' },
                { label: 'Mean (x̄)', value: statsSolution.mean, tid: 'stats-mean' },
                { label: 'Median', value: statsSolution.median, tid: 'stats-median' },
                { label: 'Pop. Std Dev (σ)', value: statsSolution.populationStdDev, tid: 'stats-sd' },
                {
                  label: 'Sample SD (s)',
                  value: statsSolution.count > 1 ? statsSolution.sampleStdDev : 'N/A',
                  tid: 'stats-sample-sd',
                },
              ].map((m) => (
                <div
                  key={m.tid}
                  className="rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] px-3 py-2"
                >
                  <p className="text-[11px] text-slate-500 dark:text-slate-400">{m.label}</p>
                  <p
                    data-testid={m.tid}
                    className="font-tnum text-base font-bold text-[#0F172A] dark:text-[#F1F5F9]"
                  >
                    {m.value}
                  </p>
                </div>
              ))}
            </div>
            <p className="text-[11px] font-semibold tracking-wider text-slate-500 dark:text-slate-400 uppercase">
              Step-by-Step Breakdown
            </p>
            <div className="flex flex-col gap-2">
              {statsSolution.steps.map((step, i) => (
                <div
                  key={i}
                  className="rounded-xl bg-white dark:bg-[#141923] border border-[#DCE3EC] dark:border-[#232D3F] px-3 py-2 text-xs sm:text-sm text-[#0F172A] dark:text-[#F1F5F9] font-tnum"
                >
                  {step}
                </div>
              ))}
            </div>
          </>
        )}
      </div>
    </div>
  );

  return (
    <div
      data-testid="student-hub-view"
      className="flex-1 min-h-0 flex flex-col gap-2.5 px-3 sm:px-4 pb-3 pt-1 overflow-hidden"
    >
      {/* Top Tab Switcher */}
      <div className="rounded-2xl bg-[#EAF0F6] dark:bg-[#10151E] border border-[#DCE3EC] dark:border-[#232D3F] p-1 grid grid-cols-2 gap-1.5 shrink-0">
        <button
          type="button"
          data-testid="hub-tab-cgpa"
          onClick={() => setActiveTab('cgpa')}
          className={`flex items-center justify-center gap-1.5 py-2.5 px-3 rounded-xl text-xs sm:text-sm font-semibold border transition-colors cursor-pointer ${
            activeTab === 'cgpa'
              ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF]'
              : 'border-transparent text-slate-600 dark:text-slate-300'
          }`}
        >
          <GraduationCap className="w-4 h-4" />
          <span>CGPA Calculator</span>
        </button>
        <button
          type="button"
          data-testid="hub-tab-solvers"
          onClick={() => setActiveTab('solvers')}
          className={`flex items-center justify-center gap-1.5 py-2.5 px-3 rounded-xl text-xs sm:text-sm font-semibold border transition-colors cursor-pointer ${
            activeTab === 'solvers'
              ? 'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF]'
              : 'border-transparent text-slate-600 dark:text-slate-300'
          }`}
        >
          <Sigma className="w-4 h-4" />
          <span>Step Solvers</span>
        </button>
      </div>

      <AnimatePresence mode="wait" initial={false}>
        <motion.div
          key={activeTab}
          initial={{ opacity: 0, x: 8 }}
          animate={{ opacity: 1, x: 0 }}
          exit={{ opacity: 0, x: -8 }}
          transition={{ duration: 0.18, ease: 'easeOut' }}
          className="flex-1 min-h-0 flex flex-col overflow-hidden"
        >
          {isSplitPane ? (
            <div className="flex-1 min-h-0 grid grid-cols-[42%_1fr] gap-3.5 overflow-hidden">
              <div className="min-h-0 overflow-y-auto precision-scroll">
                {activeTab === 'cgpa' ? cgpaSummaryPanel : solversInputPanel}
              </div>
              <div className="min-h-0 flex flex-col overflow-hidden">
                {activeTab === 'cgpa' ? coursesListPanel : solversOutputPanel}
              </div>
            </div>
          ) : (
            <div className="flex-1 min-h-0 flex flex-col gap-2.5 overflow-hidden">
              <div className="shrink-0">
                {activeTab === 'cgpa' ? cgpaSummaryPanel : solversInputPanel}
              </div>
              <div className="flex-1 min-h-0 flex flex-col overflow-hidden">
                {activeTab === 'cgpa' ? coursesListPanel : solversOutputPanel}
              </div>
            </div>
          )}
        </motion.div>
      </AnimatePresence>
    </div>
  );
};
