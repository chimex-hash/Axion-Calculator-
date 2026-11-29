import React from 'react';
import { motion } from 'motion/react';
import { triggerHaptic } from '../utils/haptics';

export type PrecisionKeyVariant =
  | 'digit'
  | 'scientific'
  | 'operator'
  | 'utility'
  | 'equals'
  | 'active';

interface PrecisionKeyProps {
  label: string;
  ariaLabel?: string;
  onPress: () => void;
  variant?: PrecisionKeyVariant;
  hapticsEnabled?: boolean;
  className?: string;
  size?: 'sci' | 'digit' | 'op';
}

export const PrecisionKey: React.FC<PrecisionKeyProps> = ({
  label,
  ariaLabel,
  onPress,
  variant = 'digit',
  hapticsEnabled = true,
  className = '',
  size,
}) => {
  const handleClick = () => {
    triggerHaptic(hapticsEnabled);
    onPress();
  };

  const resolvedSize =
    size ??
    (variant === 'scientific' || variant === 'active'
      ? 'sci'
      : variant === 'operator' || variant === 'equals'
        ? 'op'
        : 'digit');

  const variantClasses: Record<PrecisionKeyVariant, string> = {
    digit:
      'bg-white dark:bg-[#141923] text-[#0F172A] dark:text-[#F1F5F9] border-[#DCE3EC] dark:border-[#232D3F] hover:bg-slate-50 dark:hover:bg-[#1B2230] active:border-[#007C91]/70 dark:active:border-[#00E5FF]/70 active:shadow-[0_0_12px_rgba(0,229,255,0.16)] shadow-sm dark:shadow-[0_2px_8px_rgba(0,0,0,0.45)] font-bold',
    scientific:
      'bg-[#F8FAFC] dark:bg-[#111722] text-[#334155] dark:text-[#CBD5E1] border-[#DCE3EC] dark:border-[#1E293B] hover:bg-slate-100 dark:hover:bg-[#172030] active:border-[#007C91]/70 dark:active:border-[#00E5FF]/70 active:shadow-[0_0_10px_rgba(0,229,255,0.14)] shadow-xs dark:shadow-[0_1px_6px_rgba(0,0,0,0.35)] font-medium',
    operator:
      'bg-[#E6F4F8] dark:bg-[#16222E] text-[#007C91] dark:text-[#00E5FF] border-[#007C91]/30 dark:border-[#00E5FF]/30 hover:bg-[#D8EEF5] dark:hover:bg-[#1A2B3A] active:border-[#007C91] dark:active:border-[#00E5FF] active:shadow-[0_0_14px_rgba(0,229,255,0.22)] shadow-sm dark:shadow-[0_2px_8px_rgba(0,229,255,0.08)] font-bold',
    utility:
      'bg-[#FFF1F2] dark:bg-[#23141B] text-[#E11D48] dark:text-[#FB7185] border-[#FECDD3] dark:border-[#FB7185]/30 hover:bg-[#FFE4E6] dark:hover:bg-[#2D1822] active:border-[#E11D48] dark:active:border-[#FB7185] active:shadow-[0_0_12px_rgba(251,113,133,0.22)] shadow-xs font-bold',
    equals:
      'bg-[#007C91] dark:bg-[#00E5FF] text-white dark:text-[#04131A] border-[#007C91] dark:border-[#00E5FF] hover:bg-[#00697B] dark:hover:bg-[#33ECFF] active:shadow-[0_0_20px_rgba(0,229,255,0.45)] shadow-md shadow-[#007C91]/25 dark:shadow-[0_4px_18px_rgba(0,229,255,0.35)] font-bold',
    active:
      'bg-[#007C91]/15 dark:bg-[#00E5FF]/20 text-[#007C91] dark:text-[#00E5FF] border-[#007C91] dark:border-[#00E5FF] active:shadow-[0_0_12px_rgba(0,229,255,0.25)] shadow-sm font-semibold',
  };

  const sizeClasses: Record<'sci' | 'digit' | 'op', string> = {
    sci: 'text-[13px] sm:text-[15px] min-h-[38px] sm:min-h-[42px]',
    digit: 'text-lg sm:text-[22px] min-h-[46px] sm:min-h-[52px]',
    op: 'text-xl sm:text-[23px] min-h-[46px] sm:min-h-[52px]',
  };

  return (
    <motion.button
      type="button"
      onClick={handleClick}
      aria-label={ariaLabel ?? label}
      whileTap={{ scale: 0.94 }}
      transition={{ type: 'spring', stiffness: 700, damping: 34 }}
      className={`
        relative flex items-center justify-center w-full h-full
        rounded-[16px] border select-none cursor-pointer
        transition-colors duration-150
        focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#007C91] dark:focus-visible:outline-[#00E5FF]
        whitespace-nowrap px-1.5
        ${variantClasses[variant]}
        ${sizeClasses[resolvedSize]}
        ${className}
      `}
    >
      {label}
    </motion.button>
  );
};
