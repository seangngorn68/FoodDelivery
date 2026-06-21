import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ToastService, Toast, ToastType } from '../../core/services/toast.service';

@Component({
  selector: 'app-toast',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './toast.component.html',
  styleUrls: ['./toast.component.scss']
})
export class ToastComponent {
  private toastService = inject(ToastService);
  readonly toasts$ = this.toastService.toasts$;

  readonly icons: Record<ToastType, string> = {
    success: '✓',
    error:   '✕',
    info:    'i',
    warning: '!'
  };

  dismiss(id: number): void {
    this.toastService.dismiss(id);
  }

  trackById(_: number, t: Toast): number {
    return t.id;
  }
}
