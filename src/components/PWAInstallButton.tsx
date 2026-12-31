import React, { useState } from 'react';
import { Download, Share2, X } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { usePWAInstall } from '../hooks/usePWAInstall';

interface PWAInstallButtonProps {
  variant?: 'card' | 'compact';
}

export const PWAInstallButton: React.FC<PWAInstallButtonProps> = ({
  variant = 'card',
}) => {
  const { isInstalled, isIOS, canPrompt, promptInstall } = usePWAInstall();
  const [iosGuideOpen, setIosGuideOpen] = useState(false);

  // Never show when already running as an installed standalone app
  if (isInstalled) return null;
  if (!canPrompt && !isIOS) return null;

  const handleClick = async () => {
    if (canPrompt) {
      await promptInstall();
    } else if (isIOS) {
      setIosGuideOpen(true);
    }
  };

  return (
    <>
      {variant === 'compact' ? (
        <button
          type="button"
          onClick={() => void handleClick()}
          className="w-full min-h-[40px] flex items-center justify-center lg:justify-start gap-2 px-3 rounded-xl border border-[#D8B467]/45 bg-[#D8B467]/12 text-[#0F3F33] dark:text-[#F3D78D] text-xs font-semibold hover:border-[#D8B467] transition-colors cursor-pointer"
        >
          {canPrompt ? (
            <Download className="w-4 h-4 shrink-0" />
          ) : (
            <Share2 className="w-4 h-4 shrink-0" />
          )}
          <span className="hidden lg:inline">تثبيت التطبيق على الجهاز</span>
        </button>
      ) : (
        <button
          type="button"
          onClick={() => void handleClick()}
          className="w-full min-h-[44px] px-4 rounded-xl bg-[#0F3F33] text-[#F7F5EF] dark:bg-[#D8B467] dark:text-[#082019] text-sm font-semibold flex items-center justify-center gap-2 hover:opacity-92 transition-opacity cursor-pointer"
        >
          {canPrompt ? <Download className="w-4 h-4" /> : <Share2 className="w-4 h-4" />}
          <span>{canPrompt ? 'تثبيت هداية كتطبيق أوفلاين' : 'طريقة التثبيت على iPhone'}</span>
        </button>
      )}

      <AnimatePresence>
        {iosGuideOpen && (
          <div
            className="fixed inset-0 z-50 flex items-center justify-center p-4"
            role="dialog"
            aria-modal="true"
            aria-label="تثبيت تطبيق هداية على iOS"
          >
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={() => setIosGuideOpen(false)}
              className="absolute inset-0 bg-[#05140F]/70"
            />
            <motion.div
              initial={{ scale: 0.96, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.96, opacity: 0 }}
              className="relative w-full max-w-sm rounded-2xl border border-[#D8B467]/40 bg-[#FFFFFF] dark:bg-[#0D2C23] p-5 space-y-3 text-right"
            >
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-semibold text-[#0F3F33] dark:text-[#F4D98C]">
                  تثبيت هداية على شاشة جهازك
                </h3>
                <button
                  type="button"
                  onClick={() => setIosGuideOpen(false)}
                  aria-label="إغلاق"
                  className="p-1 cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
              <ol className="list-decimal pr-4 text-xs text-[#4C5C57] dark:text-[#C4D3CC] space-y-2 leading-relaxed">
                <li>اضغط على زر المشاركة في متصفح Safari أسفل الشاشة.</li>
                <li>اختر «إضافة إلى الشاشة الرئيسية» (Add to Home Screen).</li>
                <li>اضغط «إضافة» وسيعمل تطبيق هداية بالكامل بدون إنترنت.</li>
              </ol>
            </motion.div>
          </div>
        )}
      </AnimatePresence>
    </>
  );
};
