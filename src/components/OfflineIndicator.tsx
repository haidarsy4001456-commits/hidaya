import React, { useEffect, useState } from 'react';
import { WifiOff } from 'lucide-react';

/**
 * Subtle offline notice displayed only when the browser loses network access.
 * HIDAYA continues functioning 100% locally offline.
 */
export const OfflineIndicator: React.FC = () => {
  const [offline, setOffline] = useState(
    typeof navigator !== 'undefined' ? !navigator.onLine : false
  );

  useEffect(() => {
    const onOffline = () => setOffline(true);
    const onOnline = () => setOffline(false);
    window.addEventListener('offline', onOffline);
    window.addEventListener('online', onOnline);
    return () => {
      window.removeEventListener('offline', onOffline);
      window.removeEventListener('online', onOnline);
    };
  }, []);

  if (!offline) return null;

  return (
    <div
      role="status"
      className="fixed top-2 left-1/2 -translate-x-1/2 z-50 px-3 py-1.5 rounded-full bg-[#0F3F33] text-[#F4D98C] border border-[#D8B467]/60 text-[11px] font-medium flex items-center gap-1.5 shadow-md"
    >
      <WifiOff className="w-3.5 h-3.5" />
      <span>وضع أوفلاين — جميع الأذكار والبيانات محفوظة محلياً</span>
    </div>
  );
};
