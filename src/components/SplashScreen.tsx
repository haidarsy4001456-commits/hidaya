import React from 'react';
import { motion } from 'motion/react';

interface SplashScreenProps {
  isDark: boolean;
}

/**
 * Calm, brief launch splash screen displaying the approved full-bleed emerald
 * and gold Hidaya icon on the active theme background (#0A1F18 dark / #F7F6F0 light).
 */
export const SplashScreen: React.FC<SplashScreenProps> = ({ isDark }) => {
  return (
    <motion.div
      key="hidaya-splash"
      initial={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      transition={{ duration: 0.4, ease: 'easeOut' }}
      aria-label="شاشة بداية تطبيق هداية — رفيق كل مسلم"
      dir="rtl"
      className={`fixed inset-0 z-[100] flex flex-col items-center justify-center px-6 select-none ${
        isDark ? 'bg-[#0A1F18]' : 'bg-[#F7F6F0]'
      }`}
    >
      {/* Subtle ambient glow centered behind the icon */}
      <div
        aria-hidden="true"
        className={`pointer-events-none absolute w-72 h-72 rounded-full blur-3xl ${
          isDark ? 'bg-[#1D5A44]/35' : 'bg-[#B5913D]/14'
        }`}
      />

      <motion.div
        initial={{ opacity: 0, scale: 0.94 }}
        animate={{ opacity: 1, scale: 1 }}
        transition={{ duration: 0.42, ease: [0.22, 1, 0.36, 1] }}
        className="relative flex flex-col items-center gap-5"
      >
        <div
          className={`w-40 h-40 md:w-44 md:h-44 rounded-[32px] overflow-hidden border ${
            isDark
              ? 'border-[#DFBE6A]/45 shadow-[0_18px_48px_rgba(0,0,0,0.45)] bg-[#0D2E23]'
              : 'border-[#B5913D]/40 shadow-[0_18px_42px_rgba(13,46,35,0.22)] bg-[#0D2E23]'
          }`}
        >
          <img
            src="/pwa-512x512.png"
            alt="شعار تطبيق هداية"
            width={176}
            height={176}
            className="w-full h-full object-cover block"
            decoding="sync"
            loading="eager"
          />
        </div>

        <p
          className={`text-sm font-medium tracking-normal ${
            isDark ? 'text-[#DFBE6A]/85' : 'text-[#64706A]'
          }`}
        >
          هداية — رفيق كل مسلم
        </p>
      </motion.div>
    </motion.div>
  );
};
