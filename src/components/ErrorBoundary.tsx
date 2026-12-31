import React from 'react';

interface State {
  hasError: boolean;
  message: string;
}

export class ErrorBoundary extends React.Component<
  { children: React.ReactNode },
  State
> {
  constructor(props: { children: React.ReactNode }) {
    super(props);
    this.state = { hasError: false, message: '' };
  }

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, message: error.message };
  }

  render() {
    if (this.state.hasError) {
      return (
        <div className="min-h-screen flex items-center justify-center bg-[#F7F5EF] dark:bg-[#111816] text-[#202A27] dark:text-[#F2EFE7] p-6">
          <div className="max-w-md w-full rounded-2xl border border-[#104638]/15 dark:border-[#D2B16E]/20 bg-white dark:bg-[#18221F] p-6 space-y-4">
            <h1 className="text-lg font-semibold">HIDAYA – هداية</h1>
            <p className="text-sm text-[#5A6662] dark:text-[#A1AEA9]">
              حدث خطأ غير متوقع أثناء تشغيل التطبيق. يمكنك إعادة تحميل الصفحة للاستمرار.
            </p>
            <p className="text-xs font-mono-tabular break-words text-[#5A6662] dark:text-[#A1AEA9]">
              {this.state.message}
            </p>
            <button
              type="button"
              onClick={() => window.location.reload()}
              className="w-full min-h-[44px] rounded-xl bg-[#104638] text-[#F7F5EF] text-sm font-medium hover:bg-[#0B3328] transition-colors"
            >
              إعادة تحميل التطبيق / Reload
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
