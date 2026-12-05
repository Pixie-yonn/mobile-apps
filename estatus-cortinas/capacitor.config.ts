import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.pixieyonn.estatuscortinas',
  appName: 'Estatus de Cortinas',
  webDir: '.',
  server: {
    androidScheme: 'https'
  }
};

export default config;
