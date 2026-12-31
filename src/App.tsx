/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React, { useEffect, useState } from 'react';
import { AnimatePresence } from 'motion/react';
import { AppProvider, useApp } from './context/AppContext';
import { ErrorBoundary } from './components/ErrorBoundary';
import { AdaptiveScaffold } from './components/AdaptiveScaffold';
import { HomeScreen } from './components/HomeScreen';
import { CounterScreen } from './components/CounterScreen';
import { AthkarScreen } from './components/AthkarScreen';
import { RemindersScreen } from './components/RemindersScreen';
import { StatsScreen } from './components/StatsScreen';
import { SettingsScreen } from './components/SettingsScreen';
import { SplashScreen } from './components/SplashScreen';

const HidayaWorkspace: React.FC = () => {
  const { isReady, activeRoute, preferences } = useApp();
  const [splashTimerDone, setSplashTimerDone] = useState(false);
  const isDark = preferences.themeMode === 'dark_emerald';

  useEffect(() => {
    const prefersReduced =
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
    const delayMs = prefersReduced ? 450 : 1550;
    const timer = window.setTimeout(() => setSplashTimerDone(true), delayMs);
    return () => window.clearTimeout(timer);
  }, []);

  return (
    <>
      {isReady && (
        <AdaptiveScaffold>
          {activeRoute === 'home' && <HomeScreen />}
          {activeRoute === 'counter' && <CounterScreen />}
          {activeRoute === 'athkar' && <AthkarScreen />}
          {activeRoute === 'reminders' && <RemindersScreen />}
          {activeRoute === 'stats' && <StatsScreen />}
          {activeRoute === 'settings' && <SettingsScreen />}
        </AdaptiveScaffold>
      )}
      <AnimatePresence>
        {(!splashTimerDone || !isReady) && <SplashScreen isDark={isDark} />}
      </AnimatePresence>
    </>
  );
};

export default function App() {
  return (
    <ErrorBoundary>
      <AppProvider>
        <HidayaWorkspace />
      </AppProvider>
    </ErrorBoundary>
  );
}
