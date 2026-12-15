import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { IonApp, IonRouterOutlet, IonSpinner } from '@ionic/angular';
import { AtualizacaoAppService } from './core/services/atualizacao-app.service';

@Component({
  selector: 'app-root',
  templateUrl: './app.html',
  styleUrl: './app.scss',
  imports: [IonApp, IonRouterOutlet, IonSpinner],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App implements OnInit {
  readonly atualizacao = inject(AtualizacaoAppService);

  ngOnInit(): void {
    this.atualizacao.iniciar();
  }

  formatarTamanho(bytes: number): string {
    return `${(bytes / 1024 / 1024).toFixed(1).replace('.', ',')} MB`;
  }
}
