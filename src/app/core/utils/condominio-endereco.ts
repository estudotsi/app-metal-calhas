export interface CondominioEndereco {
  condominio?: string | null;
  quadra?: string | null;
  lote?: string | null;
}

/** Ex.: "Cond. Jardim das Flores · Qd 5 · Lt 12". Vazio quando nada foi informado. */
export function formatarCondominioEndereco(registro: CondominioEndereco | null | undefined): string {
  if (!registro) return '';

  const condominio = registro.condominio?.trim();
  const quadra = registro.quadra?.trim();
  const lote = registro.lote?.trim();

  return [
    condominio ? `Cond. ${condominio}` : '',
    quadra ? `Qd ${quadra}` : '',
    lote ? `Lt ${lote}` : '',
  ]
    .filter(Boolean)
    .join(' · ');
}
