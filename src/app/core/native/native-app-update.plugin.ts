import { registerPlugin } from '@capacitor/core';

interface NativeAppUpdatePlugin {
  getVersion(): Promise<{ versionCode: number; versionName: string }>;
  /** Baixa o APK e abre o instalador. Rejeita com code 'SEM_PERMISSAO' quando abre a tela de permissão. */
  downloadAndInstall(options: { url: string; sha256?: string }): Promise<void>;
  addListener(
    eventName: 'progresso',
    listener: (event: { percentual: number }) => void,
  ): Promise<{ remove: () => Promise<void> }>;
}

export const NativeAppUpdate = registerPlugin<NativeAppUpdatePlugin>('NativeAppUpdate');
