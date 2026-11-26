import type { Forma } from '../api';

export const FORMAS: Record<Forma, string> = { DINHEIRO: 'Dinheiro', PIX: 'Pix', DEBITO: 'Débito', CREDITO: 'Crédito' };

export const brl = (v: number) => Number(v).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
export const qtd = (v: number) => Number(v).toLocaleString('pt-BR', { maximumFractionDigits: 3 });

/** "1.234,56", "12,5" ou "12.5" viram número; texto inválido vira NaN. */
export function numero(texto: string): number {
  const t = texto.trim();
  const normalizado = t.includes(',') ? t.replace(/\./g, '').replace(',', '.') : t;
  return /^\d+(\.\d+)?$/.test(normalizado) ? Number(normalizado) : NaN;
}

/** Entrada do caixa: "código" ou "quantidade*código" (ex.: 3*789..., 0,350*00001). */
export function lerEntrada(texto: string): { codigo: string; quantidade: number | null } | null {
  const partes = texto.trim().split('*');
  const codigo = partes[partes.length - 1]!.trim();
  if (partes.length > 2 || !/^\d+$/.test(codigo)) return null;
  if (partes.length === 1) return { codigo, quantidade: null };
  const quantidade = numero(partes[0]!);
  return quantidade > 0 ? { codigo, quantidade } : null;
}
