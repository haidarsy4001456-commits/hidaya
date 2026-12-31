import React from 'react';
import { HIDAYA_ICON_URL } from '../data/seedAthkar';

interface HidayaLogoProps {
  size?: number;
  showText?: boolean;
  variant?: 'default' | 'inverted';
}

export const HidayaLogo: React.FC<HidayaLogoProps> = ({
  size = 40,
  showText = true,
  variant = 'default',
}) => {
  const textColor =
    variant === 'inverted'
      ? 'text-[#F6F1E4]'
      : 'text-[#0F3F33] dark:text-[#E8C87A]';

  return (
    <div className="inline-flex items-center gap-2.5 shrink-0 select-none">
      <img
        src={HIDAYA_ICON_URL}
        alt="شعار هداية"
        width={size}
        height={size}
        style={{ width: size, height: size }}
        className="rounded-xl object-cover shrink-0 border border-[#D8B467]/50 shadow-sm"
      />

      {showText && (
        <div className="flex flex-col leading-none whitespace-nowrap">
          <span className={`font-dhikr text-lg font-semibold tracking-normal ${textColor}`}>
            هُدَايَة
          </span>
          <span className="text-[10px] font-semibold tracking-[0.2em] text-[#9C7934] dark:text-[#D8B467]/85 mt-0.5">
            HIDAYA
          </span>
        </div>
      )}
    </div>
  );
};
