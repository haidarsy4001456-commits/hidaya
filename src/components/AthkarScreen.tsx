import React, { useMemo, useState } from 'react';
import {
  Heart,
  Pencil,
  Play,
  Plus,
  Search,
  Trash2,
  X,
} from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import type { AthkarCategory, DhikrEntity } from '../types/hidaya';
import { useApp } from '../context/AppContext';
import { formatDigits } from '../services/numerals';
import { ATHKAR_CATEGORY_LABELS } from '../services/statsEngine';
import type { NumeralStyle } from '../types/hidaya';

type FilterTab = 'all' | 'favorites' | 'custom' | AthkarCategory;

const FILTER_TABS: { id: FilterTab; label: string }[] = [
  { id: 'all', label: 'الكل' },
  { id: 'favorites', label: 'المفضلة' },
  { id: 'custom', label: 'أذكاري' },
  { id: 'morning', label: 'الصباح' },
  { id: 'evening', label: 'المساء' },
  { id: 'after_prayer', label: 'بعد الصلاة' },
  { id: 'sleep', label: 'النوم' },
  { id: 'wakeup', label: 'الاستيقاظ' },
  { id: 'general', label: 'عام' },
];

const CATEGORIES: AthkarCategory[] = [
  'general',
  'morning',
  'evening',
  'after_prayer',
  'sleep',
  'wakeup',
];

export const AthkarScreen: React.FC = () => {
  const {
    athkar,
    preferences,
    morningProgress,
    eveningProgress,
    toggleFavorite,
    addCustomDhikr,
    updateCustomDhikr,
    deleteCustomDhikr,
    selectDhikr,
  } = useApp();

  const numeralStyle = preferences.numeralStyle ?? 'western';

  const [filter, setFilter] = useState<FilterTab>('all');
  const [query, setQuery] = useState('');
  const [editorOpen, setEditorOpen] = useState(false);
  const [editingItem, setEditingItem] = useState<DhikrEntity | null>(null);

  const [text, setText] = useState('');
  const [virtue, setVirtue] = useState('');
  const [source, setSource] = useState('');
  const [category, setCategory] = useState<AthkarCategory>('general');
  const [targetCount, setTargetCount] = useState('33');
  const [formError, setFormError] = useState('');

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return athkar.filter((item) => {
      if (filter === 'favorites' && !item.isFavorite) return false;
      if (filter === 'custom' && !item.isCustom) return false;
      if (
        filter !== 'all' &&
        filter !== 'favorites' &&
        filter !== 'custom' &&
        item.category !== filter
      ) {
        return false;
      }
      if (!q) return true;
      return (
        item.text.toLowerCase().includes(q) ||
        item.source.toLowerCase().includes(q) ||
        (item.virtue ?? '').toLowerCase().includes(q)
      );
    });
  }, [athkar, filter, query]);

  const openCreateModal = () => {
    setEditingItem(null);
    setText('');
    setVirtue('');
    setSource('');
    setCategory('general');
    setTargetCount('33');
    setFormError('');
    setEditorOpen(true);
  };

  const openEditModal = (item: DhikrEntity) => {
    setEditingItem(item);
    setText(item.text);
    setVirtue(item.virtue ?? '');
    setSource(item.source);
    setCategory(item.category);
    setTargetCount(String(item.targetCount));
    setFormError('');
    setEditorOpen(true);
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const draft = {
      text,
      virtue,
      source: source || 'ذكر مخصص',
      category,
      targetCount: Number(targetCount),
    };
    const res = editingItem
      ? updateCustomDhikr(editingItem.id, draft)
      : addCustomDhikr(draft);

    if (!res.ok) {
      setFormError(res.error ?? 'تحقق من البيانات المدخلة.');
      return;
    }
    setEditorOpen(false);
  };

  return (
    <div className="space-y-5">
      {/* Header Row */}
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-lg md:text-xl font-semibold text-[#104638] dark:text-[#F5F2EA]">
            مكتبة الأذكار
          </h1>
          <p className="text-sm text-[#5A6662] dark:text-[#A8B9B2] mt-1 tabular-nums">
            {formatDigits(athkar.length, numeralStyle)} ذكراً موثقاً ومخصصاً · {formatDigits(athkar.filter((a) => a.isFavorite).length, numeralStyle)}{' '}
            في المفضلة
          </p>
        </div>

        <button
          type="button"
          onClick={openCreateModal}
          className="min-h-[44px] px-4 rounded-xl bg-[#104638] text-[#F7F5EF] dark:bg-[#D2B16E] dark:text-[#0B1F1A] text-sm font-bold flex items-center justify-center gap-2 cursor-pointer hover:opacity-92 transition-opacity shrink-0"
        >
          <Plus className="w-4 h-4" />
          إضافة ذكر مخصص
        </button>
      </header>

      {/* Pinned Morning & Evening Athkar Leadership Cards */}
      <section className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <WirdLeadCard
          title="أذكار الصباح"
          subtitle="بعد الفجر"
          percent={morningProgress.percent}
          completedItems={morningProgress.completedItems}
          totalItems={morningProgress.totalItems}
          numeralStyle={numeralStyle}
          onOpen={() => {
            setFilter('morning');
            if (morningProgress.nextIncompleteDhikrId) {
              selectDhikr(morningProgress.nextIncompleteDhikrId, true);
            }
          }}
        />
        <WirdLeadCard
          title="أذكار المساء"
          subtitle="بعد العصر"
          percent={eveningProgress.percent}
          completedItems={eveningProgress.completedItems}
          totalItems={eveningProgress.totalItems}
          numeralStyle={numeralStyle}
          onOpen={() => {
            setFilter('evening');
            if (eveningProgress.nextIncompleteDhikrId) {
              selectDhikr(eveningProgress.nextIncompleteDhikrId, true);
            }
          }}
        />
      </section>

      {/* Search Bar */}
      <div className="relative">
        <Search className="w-4 h-4 absolute right-3.5 top-1/2 -translate-y-1/2 text-[#5A6662] dark:text-[#A8B9B2]" />
        <input
          type="search"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="ابحث في نص الذكر أو المصدر أو الفضل..."
          className="w-full min-h-[46px] rounded-xl border border-[#104638]/14 dark:border-[#D2B16E]/18 bg-[#FFFFFF] dark:bg-[#122D26] pr-10 pl-4 text-sm text-[#202A27] dark:text-[#F5F2EA] placeholder:text-[#7B8883] focus:outline-none focus:border-[#D2B16E]"
        />
      </div>

      {/* Category Filter Tabs */}
      <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
        {FILTER_TABS.map((tab) => {
          const active = filter === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setFilter(tab.id)}
              className={`min-h-[40px] px-3.5 rounded-xl text-sm whitespace-nowrap shrink-0 border transition-colors cursor-pointer ${
                active
                  ? 'bg-[#104638] text-[#F7F5EF] border-[#104638] dark:bg-[#D2B16E] dark:text-[#0B1F1A] dark:border-[#D2B16E] font-bold'
                  : 'bg-[#FFFFFF] dark:bg-[#122D26] border-[#104638]/10 dark:border-[#D2B16E]/15 text-[#4C5C57] dark:text-[#A8B9B2] hover:text-[#104638] dark:hover:text-[#F5F2EA]'
              }`}
            >
              {tab.label}
            </button>
          );
        })}
      </div>

      {/* Athkar List */}
      {filtered.length === 0 ? (
        <div className="rounded-2xl border border-[#104638]/12 dark:border-[#D2B16E]/18 bg-[#FFFFFF] dark:bg-[#122D26] p-8 text-center space-y-2">
          <p className="text-base font-bold text-[#104638] dark:text-[#F5F2EA]">
            لا توجد أذكار مطابقة
          </p>
          <p className="text-sm text-[#5A6662] dark:text-[#A8B9B2]">
            جرّب تغيير التصنيف أو كلمة البحث، أو أضف ذكراً خاصاً بك.
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          {filtered.map((item) => (
            <article
              key={item.id}
              className="rounded-2xl border border-[#104638]/12 dark:border-[#D2B16E]/16 bg-[#FFFFFF] dark:bg-[#122D26] p-4 md:p-5 space-y-3"
            >
              <div className="flex items-start justify-between gap-3">
                <div className="text-xs text-[#5A6662] dark:text-[#A8B9B2] tabular-nums">
                  <span className="font-semibold text-[#104638] dark:text-[#D2B16E]">
                    {ATHKAR_CATEGORY_LABELS[item.category]}
                  </span>
                  {' · '}
                  <span>الهدف {formatDigits(item.targetCount, numeralStyle)}</span>
                  {item.isCustom ? ' · ذكر مخصص' : ''}
                </div>

                <button
                  type="button"
                  onClick={() => toggleFavorite(item.id)}
                  aria-label={item.isFavorite ? 'إزالة من المفضلة' : 'إضافة إلى المفضلة'}
                  className="w-10 h-10 -m-2 rounded-xl flex items-center justify-center hover:bg-[#EFECE3] dark:hover:bg-[#183A31] transition-colors cursor-pointer shrink-0"
                >
                  <Heart
                    className={`w-4 h-4 ${
                      item.isFavorite
                        ? 'fill-[#D2B16E] text-[#D2B16E]'
                        : 'text-[#5A6662] dark:text-[#A8B9B2]'
                    }`}
                  />
                </button>
              </div>

              <p className="text-lg md:text-xl font-bold leading-relaxed text-[#202A27] dark:text-[#F5F2EA]">
                {item.text}
              </p>

              {(item.virtue || item.source) && (
                <p className="text-xs md:text-sm text-[#5A6662] dark:text-[#A8B9B2] leading-relaxed">
                  {item.virtue ? `${item.virtue} ` : ''}
                  <span className="text-[#104638] dark:text-[#D2B16E]/90">
                    {item.source}
                    {item.grade ? ` · ${item.grade}` : ''}
                  </span>
                </p>
              )}

              <div className="pt-3 border-t border-[#104638]/10 dark:border-[#D2B16E]/12 flex items-center justify-between gap-2 flex-wrap">
                <button
                  type="button"
                  onClick={() => selectDhikr(item.id, true)}
                  className="min-h-[40px] px-3.5 rounded-xl bg-[#104638]/8 dark:bg-[#D2B16E]/14 text-[#104638] dark:text-[#D2B16E] text-xs font-bold flex items-center gap-1.5 hover:bg-[#104638]/14 dark:hover:bg-[#D2B16E]/22 transition-colors cursor-pointer"
                >
                  <Play className="w-3.5 h-3.5 fill-current" />
                  ابدأ التسبيح
                </button>

                {item.isCustom && (
                  <div className="flex items-center gap-1">
                    <button
                      type="button"
                      onClick={() => openEditModal(item)}
                      aria-label="تعديل الذكر"
                      className="min-h-[40px] w-10 rounded-xl flex items-center justify-center text-[#5A6662] dark:text-[#A8B9B2] hover:bg-[#EFECE3] dark:hover:bg-[#183A31] cursor-pointer"
                    >
                      <Pencil className="w-4 h-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => deleteCustomDhikr(item.id)}
                      aria-label="حذف الذكر"
                      className="min-h-[40px] w-10 rounded-xl flex items-center justify-center text-[#A33C2C] dark:text-[#E58A7A] hover:bg-[#FDF1EE] dark:hover:bg-[#3A1E1B] cursor-pointer"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                )}
              </div>
            </article>
          ))}
        </div>
      )}

      {/* Custom Dhikr Editor Modal */}
      <AnimatePresence>
        {editorOpen && (
          <div
            className="fixed inset-0 z-50 flex items-end md:items-center justify-center p-0 md:p-4"
            role="dialog"
            aria-modal="true"
            aria-label={editingItem ? 'تعديل ذكر مخصص' : 'إضافة ذكر مخصص'}
          >
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={() => setEditorOpen(false)}
              className="absolute inset-0 bg-[#071410]/60 backdrop-blur-[2px]"
            />
            <motion.form
              onSubmit={handleSave}
              initial={{ y: 36, opacity: 0 }}
              animate={{ y: 0, opacity: 1 }}
              exit={{ y: 24, opacity: 0 }}
              transition={{ duration: 0.18 }}
              className="relative w-full md:max-w-lg rounded-t-3xl md:rounded-2xl border border-[#104638]/15 dark:border-[#D2B16E]/25 bg-[#FFFFFF] dark:bg-[#122D26] p-5 space-y-4 max-h-[88vh] overflow-y-auto"
            >
              <div className="flex items-center justify-between">
                <h2 className="text-lg font-bold text-[#104638] dark:text-[#F5F2EA]">
                  {editingItem ? 'تعديل الذكر المخصص' : 'إضافة ذكر مخصص'}
                </h2>
                <button
                  type="button"
                  onClick={() => setEditorOpen(false)}
                  aria-label="إغلاق"
                  className="w-10 h-10 rounded-xl flex items-center justify-center hover:bg-[#EFECE3] dark:hover:bg-[#183A31] cursor-pointer"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>

              <div className="space-y-1.5">
                <label className="text-sm font-semibold text-[#202A27] dark:text-[#F5F2EA]">
                  نص الذكر *
                </label>
                <textarea
                  rows={3}
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  placeholder="مثال: رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ"
                  className="w-full rounded-xl border border-[#104638]/16 dark:border-[#D2B16E]/22 bg-[#F7F5EF] dark:bg-[#0B1F1A] p-3 text-sm focus:outline-none focus:border-[#D2B16E]"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div className="space-y-1.5">
                  <label className="text-sm font-semibold text-[#202A27] dark:text-[#F5F2EA]">
                    التصنيف
                  </label>
                  <select
                    value={category}
                    onChange={(e) => setCategory(e.target.value as AthkarCategory)}
                    className="w-full min-h-[44px] rounded-xl border border-[#104638]/16 dark:border-[#D2B16E]/22 bg-[#F7F5EF] dark:bg-[#0B1F1A] px-3 text-sm focus:outline-none focus:border-[#D2B16E]"
                  >
                    {CATEGORIES.map((c) => (
                      <option key={c} value={c}>
                        {ATHKAR_CATEGORY_LABELS[c]}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="space-y-1.5">
                  <label className="text-sm font-semibold text-[#202A27] dark:text-[#F5F2EA]">
                    عدد التكرار (1–10000)
                  </label>
                  <input
                    type="number"
                    min={1}
                    max={10000}
                    value={targetCount}
                    onChange={(e) => setTargetCount(e.target.value)}
                    className="w-full min-h-[44px] rounded-xl border border-[#104638]/16 dark:border-[#D2B16E]/22 bg-[#F7F5EF] dark:bg-[#0B1F1A] px-3 text-sm font-mono-tabular focus:outline-none focus:border-[#D2B16E]"
                  />
                </div>
              </div>

              <div className="space-y-1.5">
                <label className="text-sm font-semibold text-[#202A27] dark:text-[#F5F2EA]">
                  المصدر أو الملاحظة (اختياري)
                </label>
                <input
                  type="text"
                  value={source}
                  onChange={(e) => setSource(e.target.value)}
                  placeholder="مثال: دعاء مأثور أو ذكر شخصي"
                  className="w-full min-h-[44px] rounded-xl border border-[#104638]/16 dark:border-[#D2B16E]/22 bg-[#F7F5EF] dark:bg-[#0B1F1A] px-3 text-sm focus:outline-none focus:border-[#D2B16E]"
                />
              </div>

              <div className="space-y-1.5">
                <label className="text-sm font-semibold text-[#202A27] dark:text-[#F5F2EA]">
                  الفضل أو المعنى (اختياري)
                </label>
                <input
                  type="text"
                  value={virtue}
                  onChange={(e) => setVirtue(e.target.value)}
                  placeholder="وصف مختصر يظهر أسفل الذكر"
                  className="w-full min-h-[44px] rounded-xl border border-[#104638]/16 dark:border-[#D2B16E]/22 bg-[#F7F5EF] dark:bg-[#0B1F1A] px-3 text-sm focus:outline-none focus:border-[#D2B16E]"
                />
              </div>

              {formError && (
                <p className="text-xs font-semibold text-[#A33C2C] dark:text-[#F29C8E]">
                  {formError}
                </p>
              )}

              <div className="grid grid-cols-2 gap-2.5 pt-2">
                <button
                  type="button"
                  onClick={() => setEditorOpen(false)}
                  className="min-h-[44px] rounded-xl border border-[#104638]/16 dark:border-[#D2B16E]/25 text-sm font-semibold cursor-pointer"
                >
                  إلغاء
                </button>
                <button
                  type="submit"
                  className="min-h-[44px] rounded-xl bg-[#104638] text-[#F7F5EF] dark:bg-[#D2B16E] dark:text-[#0B1F1A] text-sm font-bold cursor-pointer"
                >
                  حفظ الذكر
                </button>
              </div>
            </motion.form>
          </div>
        )}
      </AnimatePresence>
    </div>
  );
};

interface WirdLeadCardProps {
  title: string;
  subtitle: string;
  percent: number;
  completedItems: number;
  totalItems: number;
  numeralStyle: NumeralStyle;
  onOpen: () => void;
}

const WirdLeadCard: React.FC<WirdLeadCardProps> = ({
  title,
  subtitle,
  percent,
  completedItems,
  totalItems,
  numeralStyle,
  onOpen,
}) => (
  <button
    type="button"
    onClick={onOpen}
    className="dhikr-ornate-card rounded-2xl bg-[#FFFFFF]/95 dark:bg-[#0D2C23]/95 p-4 text-right space-y-2.5 cursor-pointer hover:border-[#D4AF37] transition-colors focus:outline-none"
  >
    <div className="flex items-start justify-between gap-2">
      <div>
        <div className="text-base font-bold text-[#0F3F33] dark:text-[#F4D98C]">
          {title}
        </div>
        <div className="text-xs text-[#56635E] dark:text-[#A5B8B0] mt-0.5">
          {subtitle} · {formatDigits(completedItems, numeralStyle)} من {formatDigits(totalItems, numeralStyle)} ذكر
        </div>
      </div>
      <span
        dir="ltr"
        className="text-lg font-bold font-mono-tabular text-[#0F3F33] dark:text-[#E8C87A]"
      >
        {formatDigits(percent, numeralStyle)}%
      </span>
    </div>
    {/* Strictly LTR progress bar inside RTL Arabic layout */}
    <div
      dir="ltr"
      className="w-full h-2.5 rounded-full bg-[#E5DEC9] dark:bg-[#173B30] overflow-hidden"
    >
      <div
        className="h-full rounded-full bg-[#0F3F33] dark:bg-[#E0BF73] transition-all duration-200"
        style={{ width: `${Math.max(percent > 0 ? 4 : 0, percent)}%` }}
      />
    </div>
    <div className="text-xs font-bold text-[#8C6C2D] dark:text-[#E8C87A] pt-0.5">
      {percent >= 100 ? 'مكتمل · مراجعة' : 'متابعة الورد'}
    </div>
  </button>
);
