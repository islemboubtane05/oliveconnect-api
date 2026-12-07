import { Pipe, PipeTransform } from '@angular/core';

@Pipe({ name: 'statusBadge', standalone: true })
export class StatusBadgePipe implements PipeTransform {
  transform(value: string): string {
    if (!value) return 'badge';
    const ok = ['ACTIF', 'VALIDEE', 'TERMINEE', 'DISPONIBLE', 'OPTIMALE', 'PRET_A_RECOLTER', 'EXTRA', 'EXTRA_VIRGIN'];
    const warn = ['EN_ATTENTE', 'SOUMISE', 'PLANIFIEE', 'EN_COURS', 'AFFECTEE', 'URGENTE', 'VIRGIN'];
    const danger = ['SUSPENDU', 'REJETEE', 'ANNULEE', 'MAINTENANCE', 'DEPASSEE', 'LAMPANTE'];

    if (ok.includes(value)) return 'badge badge-ok';
    if (warn.includes(value)) return 'badge badge-warn';
    if (danger.includes(value)) return 'badge badge-danger';
    return 'badge badge-info';
  }
}
