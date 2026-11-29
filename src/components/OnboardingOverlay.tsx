import React, { useState } from 'react';
import { AnimatePresence, motion, type PanInfo } from 'motion/react';
import { triggerHaptic } from '../utils/haptics';

interface OnboardingOverlayProps {
  isOpen: boolean;
  hapticsEnabled?: boolean;
  onComplete: () => void;
}

const SLIDES = [
  {
    id: 'currency-units',
    title: 'Offline-First Currency & Units',
    description:
      'Convert 10+ global currencies offline with cached sync and custom rates, plus view all unit conversions at once.',
  },
  {
    id: 'student-hub',
    title: 'CGPA & Step-by-Step Solvers',
    description:
      'Track 5.0 and 4.0 GPAs across courses and inspect clear step-by-step solutions for quadratics, systems, and percentages.',
  },
  {
    id: 'everyday-money',
    title: 'Everyday Money & Expense Scratchpad',
    description:
      'Split bills with instant discount and VAT presets, or tally line-by-line expenses with one-tap summary sharing.',
  },
] as const;

const SLIDE_SPRING = { type: 'spring' as const, stiffness: 450, damping: 34 };

const HeroFrame: React.FC<{ children: React.ReactNode; testId: string }> = ({
  children,
  testId,
}) => (
  <div
    data-testid={testId}
    className="relative w-full h-[204px] rounded-[24px] bg-[#10151E] border border-[#232D3F] overflow-hidden shadow-[0_20px_50px_rgba(0,0,0,0.55)]"
  >
    {/* Native SVG architectural grid + subtle electric-teal glow */}
    <svg
      aria-hidden="true"
      className="absolute inset-0 w-full h-full pointer-events-none"
      preserveAspectRatio="none"
    >
      <defs>
        <radialGradient id="axionHeroGlow" cx="78%" cy="24%" r="65%">
          <stop offset="0%" stopColor="#00E5FF" stopOpacity="0.14" />
          <stop offset="100%" stopColor="#00E5FF" stopOpacity="0" />
        </radialGradient>
        <pattern id="axionHeroGrid" width="28" height="28" patternUnits="userSpaceOnUse">
          <path
            d="M 28 0 L 0 0 0 28"
            fill="none"
            stroke="#1E293B"
            strokeOpacity="0.35"
            strokeWidth="1"
          />
        </pattern>
      </defs>
      <rect width="100%" height="100%" fill="url(#axionHeroGrid)" />
      <rect width="100%" height="100%" fill="url(#axionHeroGlow)" />
    </svg>
    <div className="relative z-10 w-full h-full p-4">{children}</div>
  </div>
);

const CurrencyUnitsHero: React.FC = () => (
  <HeroFrame testId="onboarding-hero-0">
    <div className="h-full flex flex-col justify-between">
      <div className="flex items-center justify-between gap-2">
        <span className="text-[10px] font-semibold tracking-[0.1em] uppercase text-[#94A3B8]">
          Live &amp; Offline Sync
        </span>
        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-[#16222E] border border-[#00E5FF]/45 text-[9px] font-bold tracking-[0.07em] uppercase text-[#00E5FF]">
          <span className="w-1.5 h-1.5 rounded-full bg-[#00E5FF]" />
          OFFLINE CACHED
        </span>
      </div>

      {/* Layered conversion cards + SVG curved connector arrow */}
      <div className="relative flex items-center gap-4">
        <div className="flex-1 rounded-2xl bg-[#141923] border border-[#232D3F] px-3 py-2.5">
          <p className="text-[10px] font-semibold text-[#94A3B8]">USD</p>
          <p className="font-tnum text-base sm:text-[17px] font-bold text-[#F1F5F9]">$ 100</p>
        </div>

        <svg
          aria-hidden="true"
          viewBox="0 0 36 22"
          className="w-9 h-6 shrink-0 -mx-5 z-10"
          fill="none"
        >
          <path
            d="M2 12 C 12 4, 24 4, 32 12"
            stroke="#00E5FF"
            strokeWidth="2.2"
            strokeLinecap="round"
          />
          <path
            d="M27 8 L32 12 L27 16"
            stroke="#00E5FF"
            strokeWidth="2.2"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>

        <div className="flex-[1.25] rounded-2xl bg-[#16222E] border border-[#00E5FF]/50 px-3 py-2.5">
          <p className="text-[10px] font-semibold text-[#00E5FF]">NGN</p>
          <p className="font-tnum text-base sm:text-[17px] font-bold text-[#00E5FF]">
            ₦ 136,310
          </p>
        </div>
      </div>

      {/* Stacked unit pills */}
      <div className="flex items-center gap-1.5">
        <div className="flex-[0.85] rounded-[10px] bg-[#16222E] border border-[#00E5FF]/45 px-2 py-1.5 text-center font-tnum text-[11px] font-semibold text-[#00E5FF]">
          1 km
        </div>
        <span className="text-xs font-bold text-[#94A3B8]">=</span>
        <div className="flex-[1.1] rounded-[10px] bg-[#141923] border border-[#232D3F] px-2 py-1.5 text-center font-tnum text-[11px] font-semibold text-[#F1F5F9]">
          1,000 m
        </div>
        <div className="flex-[1.1] rounded-[10px] bg-[#141923] border border-[#232D3F] px-2 py-1.5 text-center font-tnum text-[11px] font-semibold text-[#F1F5F9]">
          3,280 ft
        </div>
      </div>
    </div>
  </HeroFrame>
);

const StudentHubHero: React.FC = () => {
  const radius = 48;
  const circumference = 2 * Math.PI * radius;
  const progress = 4.82 / 5.0;
  const dashOffset = circumference * (1 - progress);

  return (
    <HeroFrame testId="onboarding-hero-1">
      <div className="h-full flex items-center gap-3.5">
        {/* Electric-teal circular GPA progress ring */}
        <div className="relative w-[122px] h-[122px] shrink-0 flex items-center justify-center">
          <svg viewBox="0 0 120 120" className="w-full h-full -rotate-90" aria-hidden="true">
            <circle
              cx="60"
              cy="60"
              r={radius}
              fill="none"
              stroke="#232D3F"
              strokeWidth="10"
            />
            <circle
              cx="60"
              cy="60"
              r={radius}
              fill="none"
              stroke="#00E5FF"
              strokeOpacity="0.18"
              strokeWidth="16"
              strokeLinecap="round"
              strokeDasharray={circumference}
              strokeDashoffset={dashOffset}
            />
            <circle
              cx="60"
              cy="60"
              r={radius}
              fill="none"
              stroke="#00E5FF"
              strokeWidth="10"
              strokeLinecap="round"
              strokeDasharray={circumference}
              strokeDashoffset={dashOffset}
            />
          </svg>
          <div className="absolute inset-0 flex flex-col items-center justify-center">
            <span className="text-[9px] font-bold tracking-[0.1em] text-[#00E5FF]">GPA</span>
            <span className="font-tnum text-[21px] leading-tight font-bold text-[#F1F5F9]">
              4.82
            </span>
            <span className="font-tnum text-[11px] text-[#94A3B8]">/ 5.00</span>
          </div>
        </div>

        {/* Floating step-by-step equation card */}
        <div className="flex-1 rounded-[18px] bg-[#141923] border border-[#232D3F] p-3.5 flex flex-col gap-2 min-w-0">
          <span className="text-[9px] font-bold tracking-[0.1em] uppercase text-[#00E5FF]">
            Step Solver
          </span>
          <p className="font-tnum text-sm font-bold text-[#F1F5F9] truncate">
            ax² + bx + c = 0
          </p>
          <div className="h-px bg-[#232D3F]" />
          <div className="flex items-center justify-between gap-2">
            <span className="px-2 py-1 rounded-lg bg-[#16222E] border border-[#00E5FF]/45 font-tnum text-[11px] font-bold text-[#00E5FF]">
              Δ &gt; 0
            </span>
            <span className="text-[11px] text-[#94A3B8] truncate">2 real roots</span>
          </div>
        </div>
      </div>
    </HeroFrame>
  );
};

const EverydayMoneyHero: React.FC = () => (
  <HeroFrame testId="onboarding-hero-2">
    <div className="h-full flex items-center gap-3">
      {/* Bill-split & discount/VAT tags card */}
      <div className="flex-[0.95] rounded-2xl bg-[#141923] border border-[#232D3F] p-3 flex flex-col gap-2 min-w-0">
        <span className="text-[9px] font-bold tracking-[0.1em] uppercase text-[#94A3B8]">
          Bill &amp; Tax
        </span>
        <div className="flex items-center gap-1.5 flex-wrap">
          <span className="px-2 py-1 rounded-lg bg-[#16222E] border border-[#00E5FF]/45 font-tnum text-[11px] font-bold text-[#00E5FF]">
            -15%
          </span>
          <span className="px-2 py-1 rounded-lg bg-[#16222E] border border-[#00E5FF]/45 font-tnum text-[11px] font-bold text-[#00E5FF]">
            +7.5%
          </span>
        </div>
        <div className="h-px bg-[#232D3F]" />
        <span className="text-[11px] font-medium text-[#F1F5F9]">Split &amp; VAT ready</span>
      </div>

      {/* Itemized scratchpad receipt totaling 6,000 */}
      <div className="flex-[1.1] rounded-2xl bg-[#141923] border border-[#00E5FF]/42 p-3 flex flex-col gap-1.5 min-w-0">
        <span className="text-[9px] font-bold tracking-[0.1em] uppercase text-[#00E5FF]">
          Scratchpad
        </span>
        <div className="flex items-center justify-between text-[11px]">
          <span className="text-[#94A3B8]">Transport</span>
          <span className="font-tnum text-[#F1F5F9]">1,500</span>
        </div>
        <div className="flex items-center justify-between text-[11px]">
          <span className="text-[#94A3B8]">Books</span>
          <span className="font-tnum text-[#F1F5F9]">4,500</span>
        </div>
        <div className="h-px bg-[#232D3F] my-0.5" />
        <div className="flex items-center justify-between">
          <span className="text-xs font-bold text-[#F1F5F9]">Total</span>
          <span className="font-tnum text-base font-bold text-[#00E5FF]">6,000</span>
        </div>
      </div>
    </div>
  </HeroFrame>
);

export const OnboardingOverlay: React.FC<OnboardingOverlayProps> = ({
  isOpen,
  hapticsEnabled = true,
  onComplete,
}) => {
  const [pageState, setPageState] = useState<{ index: number; direction: number }>({
    index: 0,
    direction: 1,
  });
  const pageIndex = pageState.index;
  const direction = pageState.direction;
  const currentSlide = SLIDES[pageIndex];
  const isLast = pageIndex >= SLIDES.length - 1;

  const goToPage = (nextIndex: number) => {
    const clamped = Math.max(0, Math.min(SLIDES.length - 1, nextIndex));
    if (clamped === pageIndex) return;
    setPageState({
      index: clamped,
      direction: clamped > pageIndex ? 1 : -1,
    });
  };

  const handleDragEnd = (_event: MouseEvent | TouchEvent | PointerEvent, info: PanInfo) => {
    if (info.offset.x < -48 || info.velocity.x < -300) {
      if (!isLast) {
        triggerHaptic(hapticsEnabled);
        goToPage(pageIndex + 1);
      }
    } else if (info.offset.x > 48 || info.velocity.x > 300) {
      if (pageIndex > 0) {
        triggerHaptic(hapticsEnabled);
        goToPage(pageIndex - 1);
      }
    }
  };

  return (
    <AnimatePresence>
      {isOpen && (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.22 }}
          className="fixed inset-0 z-50 bg-[#0A0D12] text-[#F1F5F9] flex flex-col items-center overflow-hidden"
          style={{
            paddingTop: 'max(16px, env(safe-area-inset-top))',
            paddingBottom: 'max(18px, env(safe-area-inset-bottom))',
          }}
          role="dialog"
          aria-modal="true"
          aria-label="Axion Calculator Quick Tour"
          data-testid="onboarding-overlay"
        >
          <div className="w-full max-w-[520px] flex-1 min-h-0 flex flex-col justify-between px-6 py-2">
            {/* Top Bar */}
            <div className="flex items-center justify-between py-1">
              <span className="text-xs font-bold tracking-[0.14em] uppercase text-[#00E5FF]">
                AXION CALCULATOR
              </span>
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(hapticsEnabled);
                  onComplete();
                }}
                data-testid="onboarding-skip-btn"
                className="px-3 py-2 -mr-2 rounded-xl text-sm font-medium text-[#94A3B8] hover:text-[#F1F5F9] hover:bg-[#141923] transition-colors cursor-pointer"
              >
                Skip
              </button>
            </div>

            {/* Swipeable Slide Content with Hero Parallax & Scale Entrance */}
            <motion.div
              drag="x"
              dragConstraints={{ left: 0, right: 0 }}
              dragElastic={0.18}
              onDragEnd={handleDragEnd}
              className="flex-1 min-h-0 flex flex-col justify-center overflow-hidden touch-pan-y"
            >
              <AnimatePresence mode="wait" initial={false} custom={direction}>
                <motion.div
                  key={currentSlide.id}
                  custom={direction}
                  variants={{
                    enter: (dir: number) => ({ opacity: 0, x: dir * 32 }),
                    center: { opacity: 1, x: 0 },
                    exit: (dir: number) => ({ opacity: 0, x: dir * -32 }),
                  }}
                  initial="enter"
                  animate="center"
                  exit="exit"
                  transition={SLIDE_SPRING}
                  data-testid={`onboarding-card-${pageIndex}`}
                  className="flex flex-col gap-7 py-3"
                >
                  <motion.div
                    initial={{ opacity: 0, scale: 0.93, x: direction * 20 }}
                    animate={{ opacity: 1, scale: 1, x: 0 }}
                    transition={SLIDE_SPRING}
                  >
                    {pageIndex === 0 && <CurrencyUnitsHero />}
                    {pageIndex === 1 && <StudentHubHero />}
                    {pageIndex === 2 && <EverydayMoneyHero />}
                  </motion.div>

                  <div className="flex flex-col gap-2.5 text-left">
                    <h2 className="text-2xl leading-tight font-bold text-[#F1F5F9]">
                      {currentSlide.title}
                    </h2>
                    <p className="text-[15px] leading-relaxed text-[#94A3B8]">
                      {currentSlide.description}
                    </p>
                  </div>
                </motion.div>
              </AnimatePresence>
            </motion.div>

            {/* Bottom Navigation: Page Pills + Tactile CTA */}
            <div className="flex items-center justify-between pt-3 pb-1">
              <div className="flex items-center gap-2" role="tablist" aria-label="Onboarding pages">
                {SLIDES.map((slide, idx) => {
                  const active = idx === pageIndex;
                  return (
                    <button
                      key={slide.id}
                      type="button"
                      role="tab"
                      aria-selected={active}
                      aria-label={`Card ${idx + 1}: ${slide.title}`}
                      onClick={() => {
                        triggerHaptic(hapticsEnabled);
                        goToPage(idx);
                      }}
                      className={`h-2 rounded-full transition-all duration-200 cursor-pointer ${
                        active ? 'w-7 bg-[#00E5FF]' : 'w-2 bg-[#232D3F]'
                      }`}
                    />
                  );
                })}
              </div>

              <motion.button
                type="button"
                whileTap={{ scale: 0.96 }}
                transition={{ type: 'spring', stiffness: 700, damping: 34 }}
                onClick={() => {
                  triggerHaptic(hapticsEnabled);
                  if (isLast) {
                    onComplete();
                  } else {
                    goToPage(pageIndex + 1);
                  }
                }}
                data-testid={isLast ? 'onboarding-get-started-btn' : 'onboarding-next-btn'}
                className="px-6 py-3 rounded-[14px] bg-[#00E5FF] text-[#04131A] text-sm font-bold hover:opacity-95 transition-opacity cursor-pointer"
              >
                {isLast ? 'Get Started' : 'Next'}
              </motion.button>
            </div>
          </div>
        </motion.div>
      )}
    </AnimatePresence>
  );
};
