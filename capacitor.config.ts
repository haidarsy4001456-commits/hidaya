import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.hidaya.islamicapp',
  appName: 'HIDAYA',
  webDir: 'dist',
  server: {
    androidScheme: 'https',
    iosScheme: 'capacitor',
  },
  plugins: {
    SplashScreen: {
      launchShowDuration: 1800,
      launchAutoHide: true,
      backgroundColor: '#104638',
      androidSplashResourceName: 'splash',
      showSpinner: false,
    },
    LocalNotifications: {
      smallIcon: 'ic_stat_hidaya',
      iconColor: '#D2B16E',
      sound: 'adhan_chime.wav',
    },
    StatusBar: {
      style: 'DARK',
      backgroundColor: '#104638',
    },
  },
};

export default config;
