import React, { useEffect, useMemo, useState } from 'react';
import {
  BookmarkPlus,
  Check,
  Copy,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  Trash2,
  X,
} from 'lucide-react';
import { NumeralStyle } from '../types/hidaya';
import { formatDigits } from '../services/numerals';
import {
  COMPANION_MOODS,
  CompanionMoodId,
  SpiritualReflection,
  addSpiritualReflection,
  deleteSpiritualReflection,
  formatReflectionDateAr,
  getMoodById,
  getSuggestionsForMood,
  getTimeBucketLabelAr,
  getTimeOfDayBucket,
  saveLastMood,
} from '../data/spiritualCompanion';

interface SpiritualCompanionModalProps {
  open: boolean;
  isDark: boolean;
  numeralStyle: NumeralStyle;
  mood: CompanionMoodId;
  reflections: SpiritualReflection[];
  onMoodChange: (mood: CompanionMoodId) => void;
  onReflectionsChange: (next: SpiritualReflection[]) => void;
  onClose: () => void;
  onNotify: (msg: string, tone?: 'success' | 'info' | 'warning') => void;
}

export const SpiritualCompanionModal: React.FC<SpiritualCompanionModalProps> = ({
  open,
  isDark,
  numeralStyle,
  mood,
  reflections,
  onMoodChange,
  onReflectionsChange,
  onClose,
  onNotify,
}) => {
  const [suggestionIdx, setSuggestionIdx] = useState(0);
  const [draftText, setDraftText] = useState('');
  const [attachSuggestion, setAttachSuggestion] = useState(true);
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const timeBucket = useMemo(() => getTimeOfDayBucket(new Date()), [open]);
  const suggestions = useMemo(
    () => getSuggestionsForMood(mood, timeBucket),
    [mood, timeBucket]
  );
  const currentSuggestion = suggestions[suggestionIdx % Math.max(1, suggestions.length)];
  const currentMood = useMemo(() => getMoodById(mood), [mood]);

  useEffect(() => {
    setSuggestionIdx(0);
  }, [mood]);

  useEffect(() => {
    if (!open) return;
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [open, onClose]);

  if (!open || !currentSuggestion) return null;

  const handleSelectMood = (nextMood: CompanionMoodId) => {
    onMoodChange(nextMood);
    saveLastMood(nextMood);
  };

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(currentSuggestion.textAr);
      setCopiedId(currentSuggestion.id);
      onNotify('تم نسخ الذكر إلى الحافظة', 'success');
      window.setTimeout(() => setCopiedId(null), 1600);
    } catch {
      onNotify('تعذّر النسخ على هذا المتصفح', 'warning');
    }
  };

  const handleSaveReflection = (e: React.FormEvent) => {
    e.preventDefault();
    const cleaned = draftText.trim();
    if (!cleaned) {
      onNotify('اكتب تأملاً أو مقصداً روحياً قصيراً قبل الحفظ', 'info');
      return;
    }
    const updated = addSpiritualReflection(
      mood,
      cleaned,
      attachSuggestion ? currentSuggestion.textAr : undefined
    );
    onReflectionsChange(updated);
    setDraftText('');
    onNotify('تم حفظ التأمل محلياً على جهازك', 'success');
  };

  const handleDelete = (id: string) => {
    const updated = deleteSpiritualReflection(id);
    onReflectionsChange(updated);
    onNotify('تم حذف الإدخال من السجل', 'info');
  };

  const sheetBg = isDark
    ? 'bg-[#0A1F18] text-[#F5F1E6] border-[#DFBE6A]/30'
    : 'bg-[#F7F6F0] text-[#1A2B25] border-[#E6DFCE]';
  const cardBg = isDark
    ? 'bg-gradient-to-b from-[#122E24] to-[#0D251C] border-[#DFBE6A]/22'
    : 'bg-[#FFFFFF] border-[#E6DFCE]';
  const mutedText = isDark ? 'text-[#9EB5AC]' : 'text-[#5A6762]';
  const goldText = isDark ? 'text-[#DFBE6A]' : 'text-[#9C7934]';

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/55 backdrop-blur-[2px] p-0 sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="spiritual-companion-title"
      onClick={onClose}
    >
      <div
        dir="rtl"
        onClick={(e) => e.stopPropagation()}
        className={`w-full sm:max-w-lg max-h-[90vh] flex flex-col rounded-t-3xl sm:rounded-3xl border shadow-2xl overflow-hidden ${sheetBg}`}
      >
        {/* Header */}
        <div
          className={`px-5 pt-4 pb-3.5 border-b flex items-center justify-between gap-3 ${
            isDark ? 'border-[#DFBE6A]/18' : 'border-[#E6DFCE]'
          }`}
        >
          <div className="flex items-center gap-2.5 min-w-0">
            <div
              className={`w-9 h-9 rounded-xl border flex items-center justify-center shrink-0 ${
                isDark
                  ? 'bg-[#122E24] border-[#DFBE6A]/35 text-[#EED078]'
                  : 'bg-[#FCF9F0] border-[#C4A04B]/55 text-[#B5913D]'
              }`}
            >
              <Sparkles className="w-[18px] h-[18px]" strokeWidth={1.8} />
            </div>
            <div className="min-w-0">
              <h2
                id="spiritual-companion-title"
                className="text-[16px] font-bold leading-tight truncate"
              >
                الرفيق الروحاني
              </h2>
              <p className={`text-[11px] truncate ${mutedText}`}>
                {getTimeBucketLabelAr(timeBucket)} · {currentMood.promptAr}
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="إغلاق الرفيق الروحاني"
            className={`w-9 h-9 rounded-xl flex items-center justify-center transition-colors cursor-pointer shrink-0 ${
              isDark
                ? 'text-[#DFBE6A] hover:bg-[#122E24]'
                : 'text-[#31433D] hover:bg-[#ECE8DB]'
            }`}
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Scrollable Content */}
        <div className="flex-1 overflow-y-auto px-5 py-4 space-y-4">
          {/* Mood Selection */}
          <div className="space-y-2">
            <p className={`text-[12px] font-semibold ${mutedText}`}>
              كيف تشعر اليوم؟ اختر حالتك لاقتراح هادئ:
            </p>
            <div className="flex flex-wrap gap-2">
              {COMPANION_MOODS.map((item) => {
                const active = item.id === mood;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => handleSelectMood(item.id)}
                    className={`px-3.5 py-1.5 rounded-full text-[12px] font-semibold border transition-colors cursor-pointer ${
                      active
                        ? isDark
                          ? 'bg-[#DFBE6A] text-[#0A1F18] border-[#DFBE6A]'
                          : 'bg-[#1A2B25] text-[#F7F6F0] border-[#1A2B25]'
                        : isDark
                        ? 'bg-[#122E24] text-[#DCE8E3] border-[#DFBE6A]/22 hover:border-[#DFBE6A]/50'
                        : 'bg-[#FFFFFF] text-[#31433D] border-[#E6DFCE] hover:border-[#C4A04B]/60'
                    }`}
                  >
                    {item.labelAr}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Curated Offline Suggestion Card */}
          <div
            className={`rounded-2xl border p-4 space-y-3 ${
              isDark
                ? 'bg-gradient-to-b from-[#15362A] to-[#0D251C] border-[#DFBE6A]/55'
                : 'bg-[#FCF9F0] border-[#C4A04B]/70'
            }`}
          >
            <div className="flex items-center justify-between gap-2">
              <span
                className={`text-[11px] font-bold px-2.5 py-0.5 rounded-full border ${
                  isDark
                    ? 'bg-[#0A1F18]/60 border-[#DFBE6A]/35 text-[#EED078]'
                    : 'bg-[#FFFFFF] border-[#C4A04B]/45 text-[#9C7934]'
                }`}
              >
                {currentSuggestion.kindAr} مقترح · {currentMood.labelAr}
              </span>

              <button
                type="button"
                onClick={() => setSuggestionIdx((i) => i + 1)}
                className={`inline-flex items-center gap-1.5 text-[11px] font-semibold transition-opacity hover:opacity-80 cursor-pointer ${goldText}`}
              >
                <RefreshCw className="w-3.5 h-3.5" />
                اقتراح آخر
              </button>
            </div>

            <p
              className={`font-dhikr text-[19px] leading-[1.9] font-semibold text-center py-1 ${
                isDark ? 'text-[#F5F1E6]' : 'text-[#1A2B25]'
              }`}
            >
              {currentSuggestion.textAr}
            </p>

            <p className={`text-[11.5px] text-center leading-relaxed ${mutedText}`}>
              {currentSuggestion.noteAr}
              {currentSuggestion.recommendedCount ? (
                <span className={`font-semibold ${goldText}`}>
                  {' '}
                  · يُستحب {formatDigits(currentSuggestion.recommendedCount, numeralStyle)} مرات
                </span>
              ) : null}
            </p>

            <div className="flex items-center justify-center gap-2 pt-1">
              <button
                type="button"
                onClick={handleCopy}
                className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl border text-[11.5px] font-semibold transition-colors cursor-pointer ${
                  isDark
                    ? 'bg-[#0A1F18]/70 border-[#DFBE6A]/28 text-[#DCE8E3] hover:border-[#DFBE6A]/55'
                    : 'bg-[#FFFFFF] border-[#E6DFCE] text-[#31433D] hover:border-[#C4A04B]/60'
                }`}
              >
                {copiedId === currentSuggestion.id ? (
                  <Check className="w-3.5 h-3.5" />
                ) : (
                  <Copy className="w-3.5 h-3.5" />
                )}
                {copiedId === currentSuggestion.id ? 'تم النسخ' : 'نسخ'}
              </button>

              <button
                type="button"
                onClick={() => {
                  setDraftText((prev) =>
                    prev.trim() ? prev : `مقصدي اليوم في ${currentMood.labelAr}: `
                  );
                  setAttachSuggestion(true);
                }}
                className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl border text-[11.5px] font-semibold transition-colors cursor-pointer ${
                  isDark
                    ? 'bg-[#DFBE6A]/14 border-[#DFBE6A]/45 text-[#EED078] hover:bg-[#DFBE6A]/22'
                    : 'bg-[#FFFFFF] border-[#C4A04B]/60 text-[#9C7934] hover:bg-[#F5EEDB]'
                }`}
              >
                <BookmarkPlus className="w-3.5 h-3.5" />
                أضفه لمقصدي
              </button>
            </div>
          </div>

          {/* Local Spiritual Reflection Composer */}
          <form
            onSubmit={handleSaveReflection}
            className={`rounded-2xl border p-4 space-y-3 ${cardBg}`}
          >
            <div className="flex items-center justify-between gap-2">
              <h3 className="text-[13.5px] font-bold">سجل التأملات والمقاصد الروحية</h3>
              <span className={`text-[11px] font-semibold ${goldText}`}>
                {formatDigits(reflections.length, numeralStyle)} محفوظ
              </span>
            </div>

            <textarea
              value={draftText}
              onChange={(e) => setDraftText(e.target.value)}
              rows={3}
              maxLength={500}
              placeholder="دوّن خاطرة هادئة، أو نية لليوم، أو دعاءً تود تذكّره..."
              className={`w-full rounded-xl border px-3.5 py-2.5 text-[13px] leading-relaxed resize-none focus:outline-none transition-colors ${
                isDark
                  ? 'bg-[#0A1F18] border-[#DFBE6A]/25 text-[#F5F1E6] placeholder:text-[#7D968D] focus:border-[#DFBE6A]/65'
                  : 'bg-[#F7F6F0] border-[#E6DFCE] text-[#1A2B25] placeholder:text-[#7E8883] focus:border-[#C4A04B]'
              }`}
            />

            <div className="flex items-center justify-between gap-2 flex-wrap">
              <label
                className={`inline-flex items-center gap-2 text-[11.5px] cursor-pointer select-none ${mutedText}`}
              >
                <input
                  type="checkbox"
                  checked={attachSuggestion}
                  onChange={(e) => setAttachSuggestion(e.target.checked)}
                  className="accent-[#B5913D] rounded"
                />
                إرفاق الذكر المقترح مع التأمل
              </label>

              <button
                type="submit"
                className={`px-4 py-2 rounded-xl text-[12px] font-bold transition-colors cursor-pointer ${
                  isDark
                    ? 'bg-[#DFBE6A] text-[#0A1F18] hover:bg-[#EED078]'
                    : 'bg-[#1A2B25] text-[#F7F6F0] hover:bg-[#243B33]'
                }`}
              >
                حفظ التأمل
              </button>
            </div>
          </form>

          {/* Saved History */}
          <div className="space-y-2.5">
            {reflections.length === 0 ? (
              <div
                className={`rounded-2xl border border-dashed px-4 py-6 text-center text-[12px] ${
                  isDark
                    ? 'border-[#DFBE6A]/22 text-[#9EB5AC]'
                    : 'border-[#E6DFCE] text-[#6A7570]'
                }`}
              >
                لا توجد تأملات محفوظة بعد. ابدأ بكتابة نية أو خاطرة قصيرة لتبقى معك بهدوء.
              </div>
            ) : (
              reflections.map((entry) => {
                const entryMood = getMoodById(entry.mood);
                return (
                  <div
                    key={entry.id}
                    className={`rounded-2xl border p-3.5 space-y-2 ${cardBg}`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2 min-w-0">
                        <span
                          className={`text-[10.5px] font-bold px-2 py-0.5 rounded-full border shrink-0 ${
                            isDark
                              ? 'bg-[#0A1F18] border-[#DFBE6A]/30 text-[#EED078]'
                              : 'bg-[#FCF9F0] border-[#C4A04B]/45 text-[#9C7934]'
                          }`}
                        >
                          {entryMood.labelAr}
                        </span>
                        <span className={`text-[10.5px] truncate ${mutedText}`}>
                          {formatDigits(formatReflectionDateAr(entry.createdAt), numeralStyle)}
                        </span>
                      </div>

                      <button
                        type="button"
                        onClick={() => handleDelete(entry.id)}
                        aria-label="حذف التأمل"
                        className={`p-1.5 rounded-lg transition-colors cursor-pointer shrink-0 ${
                          isDark
                            ? 'text-[#9EB5AC] hover:text-[#F5B7B1] hover:bg-[#1A3F32]'
                            : 'text-[#7A847F] hover:text-[#B42318] hover:bg-[#F5ECEA]'
                        }`}
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>

                    <p className="text-[13px] leading-relaxed whitespace-pre-wrap">
                      {entry.text}
                    </p>

                    {entry.suggestionText ? (
                      <p
                        className={`text-[11.5px] font-dhikr pr-2.5 border-r-2 leading-relaxed ${
                          isDark
                            ? 'border-[#DFBE6A]/45 text-[#C8DBD3]'
                            : 'border-[#C4A04B]/60 text-[#4A5853]'
                        }`}
                      >
                        {entry.suggestionText}
                      </p>
                    ) : null}
                  </div>
                );
              })
            )}
          </div>
        </div>

        {/* Offline Privacy Footer */}
        <div
          className={`px-5 py-2.5 border-t flex items-center justify-center gap-1.5 text-[11px] ${
            isDark
              ? 'border-[#DFBE6A]/16 bg-[#081A14] text-[#9EB5AC]'
              : 'border-[#E6DFCE] bg-[#F0EDE3] text-[#5A6762]'
          }`}
        >
          <ShieldCheck className={`w-3.5 h-3.5 shrink-0 ${goldText}`} />
          <span>يُحفظ محلياً على جهازك فقط — يعمل بالكامل دون إنترنت</span>
        </div>
      </div>
    </div>
  );
};
