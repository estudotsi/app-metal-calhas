import { HttpClient } from '@angular/common/http';
import { Injectable, NgZone, computed, inject, signal } from '@angular/core';
import { Capacitor } from '@capacitor/core';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../environments/environment';
import { NativeAppUpdate } from '../native/native-app-update.plugin';

export interface VersaoPublicada {
  versionCode: number;
  versionName: string;
  versionCodeMinimo: number;
  notas?: string | null;
  tamanhoBytes: number;
  sha256: string;
}

const INTERVALO_MINIMO_MS = 30 * 60 * 1000;

/**
 * Verifica no backend se há APK mais novo (ao abrir e ao voltar para o app) e faz a atualização.
 * Abaixo da versão mínima a atualização é obrigatória.
 */
@Injectable({ providedIn: 'root' })
export class AtualizacaoAppService {
  private readonly http = inject(HttpClient);
  private readonly zone = inject(NgZone);
  private readonly versaoUrl = `${environment.apiUrl}/mobile/app/versao`;
  private readonly apkUrl = `${environment.apiUrl}/mobile/app/apk`;

  private ultimaVerificacao = 0;
  private readonly versaoAdiada = signal<number | null>(null);

  readonly versaoInstalada = signal<{ versionCode: number; versionName: string } | null>(null);
  readonly disponivel = signal<VersaoPublicada | null>(null);
  readonly obrigatoria = computed(() => {
    const disponivel = this.disponivel();
    const instalada = this.versaoInstalada();
    return !!disponivel && !!instalada && instalada.versionCode < disponivel.versionCodeMinimo;
  });
  readonly visivel = computed(
    () => !!this.disponivel() && (this.obrigatoria() || this.versaoAdiada() !== this.disponivel()?.versionCode),
  );
  readonly baixando = signal(false);
  readonly percentual = signal(0);
  readonly erro = signal('');

  iniciar(): void {
    if (!Capacitor.isNativePlatform()) return;

    void this.verificar(true);
    document.addEventListener('visibilitychange', () => {
      if (document.visibilityState === 'visible') void this.verificar(false);
    });
  }

  async verificar(forcar: boolean): Promise<void> {
    if (this.baixando()) return;
    if (!forcar && Date.now() - this.ultimaVerificacao < INTERVALO_MINIMO_MS) return;
    this.ultimaVerificacao = Date.now();

    try {
      const instalada = this.versaoInstalada() ?? (await NativeAppUpdate.getVersion());
      this.versaoInstalada.set(instalada);

      const publicada = await firstValueFrom(
        this.http.get<VersaoPublicada | null>(this.versaoUrl),
      );

      this.disponivel.set(
        publicada && publicada.versionCode > instalada.versionCode ? publicada : null,
      );
    } catch {
      // Sem rede ou backend fora: tenta de novo na próxima abertura, sem incomodar o usuário.
    }
  }

  adiar(): void {
    if (this.obrigatoria()) return;
    this.versaoAdiada.set(this.disponivel()?.versionCode ?? null);
  }

  async atualizar(): Promise<void> {
    const versao = this.disponivel();
    if (!versao || this.baixando()) return;

    this.erro.set('');
    this.percentual.set(0);
    this.baixando.set(true);

    const listener = await NativeAppUpdate.addListener('progresso', ({ percentual }) =>
      this.zone.run(() => this.percentual.set(percentual)),
    );

    try {
      await NativeAppUpdate.downloadAndInstall({ url: this.apkUrl, sha256: versao.sha256 });
    } catch (erro: unknown) {
      const mensagem = (erro as { message?: string })?.message;
      this.erro.set(mensagem || 'Não foi possível baixar a atualização. Tente novamente.');
    } finally {
      await listener.remove();
      this.baixando.set(false);
    }
  }
}
