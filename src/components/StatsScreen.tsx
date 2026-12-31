import React, { useMemo, useState } from 'react';
import { Flame, Repeat, Target, TrendingUp } from 'lucide-react';
import { useApp } from '../context/AppContext';
import { formatDigits } from '../services/numerals';
import type { NumeralStyle } from '../types/hidaya';

export const StatsScreen: React.FC = () => {
  const { stats, preferences, setActiveRoute } = useApp();
  const numeralStyle = preferences.numeralStyle ?? 'western';
  const [range, setRange] = useState<'week' | 'month'>('week');
  const [selectedDayKey, setSelectedDayKey] = useState<string | null>(null);

  const series = range === 'week' ? stats.last7Days : stats.last30Days;
  const maxSeriesVal = useMemo(
    () => Math.max(1, ...series.map((p) => p.count)),
    [series]
  );

  // Arrange 84 heatmap days into 12 columns of 7 rows
  const heatmapWeeks = useMemo(() => {
    const weeks: typeof stats.heatmapDays[] = [];
    for (let i = 0; i < stats.heatmapDays.length; i += 7) {
      weeks.push(stats.heatmapDays.slice(i, i + 7));
    }
    return weeks;
  }, [stats.heatmapDays]);

  const selectedHeatmapDay = useMemo(() => {
    if (!selectedDayKey) return null;
    return stats.heatmapDays.find((d) => d.dateKey === selectedDayKey) ?? null;
  }, [selectedDayKey, stats.heatmapDays]);

  const heatColor = (level: 0 | 1 | 2 | 3 | 4) => {
    switch (level) {
      case 0:
        return 'bg-[#EFECE3] dark:bg-[#17332B]';
      case 1:
        return 'bg-[#B9D6CC] dark:bg-[#1C5546]';
      case 2:
        return 'bg-[#6DA896] dark:bg-[#2A7C64]';
      case 3:
        return 'bg-[#1D6B55] dark:bg-[#9D854B]';
      case 4:
        return 'bg-[#104638] dark:bg-[#D2B16E]';
    }
  };

  return (
    <div className="space-y-5">
      <header>
        <h1 className="text-lg md:text-xl font-semibold text-[#104638] dark:text-[#F5F2EA]">
          الإحصائيات والاستمرارية
        </h1>
        <p className="text-sm text-[#5A6662] dark:text-[#A8B9B2] mt-1">
          متابعة حصيلتك اليومية وسلسلة المداومة خلال آخر 12 أسبوعاً
        </p>
      </header>

      {/* KPI Strip */}
      <section className="grid grid-cols-2 lg:grid-cols-4 gap-3">
        <KpiCard
          icon={<Target className="w-4 h-4 text-[#D2B16E]" />}
          label="تسبيحات اليوم"
          value={stats.todayCount}
          numeralStyle={numeralStyle}
        />
        <KpiCard
          icon={<TrendingUp className="w-4 h-4 text-[#D2B16E]" />}
          label="آخر 7 أيام"
          value={stats.weekCount}
          numeralStyle={numeralStyle}
        />
        <KpiCard
          icon={<Repeat className="w-4 h-4 text-[#D2B16E]" />}
          label="الإجمالي الكلي"
          value={stats.allTimeCount}
          sub={`${formatDigits(stats.totalCycles, numeralStyle)} دورة مكتملة`}
          numeralStyle={numeralStyle}
        />
        <KpiCard
          icon={<Flame className="w-4 h-4 text-[#D2B16E]" />}
          label="السلسلة الحالية"
          value={stats.currentStreak}
          sub={`الأطول: ${formatDigits(stats.longestStreak, numeralStyle)} يوم`}
          suffix="يوم"
          numeralStyle={numeralStyle}
        />
      </section>

      {stats.allTimeCount === 0 ? (
        <section className="rounded-2xl border border-[#104638]/12 dark:border-[#D2B16E]/18 bg-[#FFFFFF] dark:bg-[#122D26] p-8 md:p-10 text-center space-y-4">
          <p className="text-lg font-bold text-[#104638] dark:text-[#F5F2EA]">
            ابدأ أول تسبيحة لبناء سجلّك اليومي
          </p>
          <p className="text-sm text-[#5A6662] dark:text-[#A8B9B2] max-w-md mx-auto">
            تظهر هنا الرسوم البيانية، وخريطة النشاط الحرارية، وتوزيع الأذكار تلقائياً بمجرد
            استخدام العداد.
          </p>
          <button
            type="button"
            onClick={() => setActiveRoute('counter')}
            className="min-h-[44px] px-6 rounded-xl bg-[#104638] text-[#F7F5EF] dark:bg-[#D2B16E] dark:text-[#0B1F1A] text-sm font-bold cursor-pointer"
          >
            الانتقال إلى العداد
          </button>
        </section>
      ) : (
        <>
          {/* Bar Chart (Week / Month) */}
          <section className="rounded-2xl border border-[#104638]/12 dark:border-[#D2B16E]/18 bg-[#FFFFFF] dark:bg-[#122D26] p-4 md:p-6 space-y-5">
            <div className="flex items-center justify-between gap-3">
              <div>
                <h2 className="text-base font-bold text-[#104638] dark:text-[#F5F2EA]">
                  النشاط اليومي
                </h2>
                <p className="text-xs text-[#5A6662] dark:text-[#A8B9B2] mt-0.5 tabular-nums">
                  المجموع: {formatDigits(range === 'week' ? stats.weekCount : stats.monthCount, numeralStyle)} تسبيحة
                </p>
              </div>
              <div className="flex items-center rounded-xl border border-[#104638]/12 dark:border-[#D2B16E]/18 p-0.5 bg-[#F7F5EF] dark:bg-[#0B1F1A]">
                <button
                  type="button"
                  onClick={() => setRange('week')}
                  className={`min-h-[36px] px-3 rounded-lg text-xs font-bold transition-colors cursor-pointer ${
                    range === 'week'
                      ? 'bg-[#104638] text-[#F7F5EF] dark:bg-[#D2B16E] dark:text-[#0B1F1A]'
                      : 'text-[#5A6662] dark:text-[#A8B9B2]'
                  }`}
                >
                  {formatDigits(7, numeralStyle)} أيام
                </button>
                <button
                  type="button"
                  onClick={() => setRange('month')}
                  className={`min-h-[36px] px-3 rounded-lg text-xs font-bold transition-colors cursor-pointer ${
                    range === 'month'
                      ? 'bg-[#104638] text-[#F7F5EF] dark:bg-[#D2B16E] dark:text-[#0B1F1A]'
                      : 'text-[#5A6662] dark:text-[#A8B9B2]'
                  }`}
                >
                  {formatDigits(30, numeralStyle)} يوماً
                </button>
              </div>
            </div>

            <div className="h-44 flex items-end gap-1.5 md:gap-2 pt-4">
              {series.map((point, idx) => {
                const heightPct =
                  point.count > 0
                    ? Math.max(8, Math.round((point.count / maxSeriesVal) * 100))
                    : 3;
                const showLabel =
                  range === 'week' || idx === 0 || idx === series.length - 1 || idx % 6 === 0;
                return (
                  <div
                    key={point.dateKey}
                    className="flex-1 h-full flex flex-col items-center justify-end gap-1.5 min-w-0"
                    title={`${point.dateKey}: ${point.count} تسبيحة`}
                  >
                    {range === 'week' && (
                      <span className="text-[11px] font-mono-tabular text-[#5A6662] dark:text-[#A8B9B2]">
                        {point.count > 0 ? formatDigits(point.count, numeralStyle) : ''}
                      </span>
                    )}
                    <div
                      className={`w-full rounded-t-md transition-all duration-200 ${
                        point.count > 0
                          ? 'bg-[#104638] dark:bg-[#D2B16E]'
                          : 'bg-[#EFECE3] dark:bg-[#183A31]'
                      }`}
                      style={{ height: `${heightPct}%` }}
                    />
                    <span className="text-[10px] text-[#5A6662] dark:text-[#A8B9B2] truncate max-w-full">
                      {showLabel ? formatDigits(point.label, numeralStyle) : ''}
                    </span>
                  </div>
                );
              })}
            </div>
          </section>

          {/* 12-Week Activity Heatmap */}
          <section className="rounded-2xl border border-[#104638]/12 dark:border-[#D2B16E]/18 bg-[#FFFFFF] dark:bg-[#122D26] p-4 md:p-6 space-y-4">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
              <div>
                <h2 className="text-base font-bold text-[#104638] dark:text-[#F5F2EA]">
                  خريطة الالتزام ({formatDigits(12, numeralStyle)} أسبوعاً)
                </h2>
                <p className="text-xs text-[#5A6662] dark:text-[#A8B9B2] mt-0.5 tabular-nums">
                  {selectedHeatmapDay
                    ? `${formatDigits(selectedHeatmapDay.dateKey, numeralStyle)} · ${formatDigits(selectedHeatmapDay.count, numeralStyle)} تسبيحة`
                    : 'المس أي مربع لعرض عدد تسبيحات ذلك اليوم'}
                </p>
              </div>
              <div className="flex items-center gap-1.5 text-[11px] text-[#5A6662] dark:text-[#A8B9B2]">
                <span>أقل</span>
                {[0, 1, 2, 3, 4].map((lv) => (
                  <span
                    key={lv}
                    className={`w-3.5 h-3.5 rounded-[4px] ${heatColor(lv as 0 | 1 | 2 | 3 | 4)}`}
                  />
                ))}
                <span>أكثر</span>
              </div>
            </div>

            <div className="overflow-x-auto pb-1">
              <div className="grid grid-flow-col auto-cols-fr gap-1.5 min-w-[340px]">
                {heatmapWeeks.map((week, wIdx) => (
                  <div key={wIdx} className="grid grid-rows-7 gap-1.5">
                    {week.map((day) => (
                      <button
                        key={day.dateKey}
                        type="button"
                        onClick={() => setSelectedDayKey(day.dateKey)}
                        aria-label={`${day.dateKey}: ${day.count} تسبيحة`}
                        title={`${day.dateKey}: ${day.count} تسبيحة`}
                        className={`aspect-square w-full min-w-[14px] rounded-[4px] transition-transform hover:scale-110 cursor-pointer ${heatColor(
                          day.level
                        )} ${
                          selectedDayKey === day.dateKey
                            ? 'ring-2 ring-[#D2B16E] ring-offset-1 dark:ring-offset-[#122D26]'
                            : ''
                        }`}
                      />
                    ))}
                  </div>
                ))}
              </div>
            </div>
          </section>

          {/* Distribution by Dhikr */}
          <section className="rounded-2xl border border-[#104638]/12 dark:border-[#D2B16E]/18 bg-[#FFFFFF] dark:bg-[#122D26] p-4 md:p-6 space-y-4">
            <h2 className="text-base font-bold text-[#104638] dark:text-[#F5F2EA]">
              توزيع الأذكار الأكثر تكراراً
            </h2>
            <div className="space-y-3.5">
              {stats.dhikrDistribution.map((item) => (
                <div key={item.dhikrId} className="space-y-1.5">
                  <div className="flex items-baseline justify-between gap-3 text-sm">
                    <span className="font-semibold text-[#202A27] dark:text-[#F5F2EA] truncate">
                      {item.text}
                    </span>
                    <span className="text-xs font-mono-tabular text-[#5A6662] dark:text-[#A8B9B2] shrink-0">
                      {formatDigits(item.count, numeralStyle)} · {formatDigits(item.percentage, numeralStyle)}%
                    </span>
                  </div>
                  <div className="h-2 rounded-full bg-[#EFECE3] dark:bg-[#183A31] overflow-hidden">
                    <div
                      className="h-full rounded-full bg-[#104638] dark:bg-[#D2B16E]"
                      style={{ width: `${Math.max(4, item.percentage)}%` }}
                    />
                  </div>
                </div>
              ))}
            </div>
          </section>
        </>
      )}
    </div>
  );
};

interface KpiCardProps {
  icon: React.ReactNode;
  label: string;
  value: number;
  sub?: string;
  suffix?: string;
  numeralStyle: NumeralStyle;
}

const KpiCard: React.FC<KpiCardProps> = ({ icon, label, value, sub, suffix, numeralStyle }) => (
  <div className="rounded-2xl border border-[#104638]/12 dark:border-[#D2B16E]/16 bg-[#FFFFFF] dark:bg-[#122D26] p-4 space-y-2">
    <div className="flex items-center justify-between gap-2 text-xs text-[#5A6662] dark:text-[#A8B9B2]">
      <span>{label}</span>
      {icon}
    </div>
    <div className="flex items-baseline gap-1.5">
      <span dir="ltr" className="text-xl font-semibold font-mono-tabular text-[#104638] dark:text-[#F5F2EA]">
        {formatDigits(value.toLocaleString('en-US'), numeralStyle)}
      </span>
      {suffix && (
        <span className="text-xs text-[#5A6662] dark:text-[#A8B9B2]">{suffix}</span>
      )}
    </div>
    {sub && (
      <div className="text-[11px] text-[#5A6662] dark:text-[#A8B9B2] tabular-nums">
        {sub}
      </div>
    )}
  </div>
);
