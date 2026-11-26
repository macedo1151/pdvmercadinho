export type Unidade = 'UN' | 'KG';
export type Forma = 'DINHEIRO' | 'PIX' | 'DEBITO' | 'CREDITO';

export interface Produto {
  id: number; nome: string; codigoBarras: string | null; codigoBalanca: string | null; unidade: Unidade;
  preco: number; estoqueAtual: number; estoqueMinimo: number; abaixoDoMinimo: boolean;
}
export interface Item {
  id: number; produto: string; unidade: Unidade; quantidade: number; precoUnitario: number; total: number;
  cancelado: boolean;
}
export interface Venda { id: number; status: string; itens: Item[]; total: number; troco: number }
export interface Caixa {
  operador: string; valorAbertura: number; totalRecebido: number; dinheiroEsperado: number;
  recebidoPorForma: Record<Forma, number>; diferenca: number | null;
}
export interface Relatorio {
  vendas: number; faturamento: number; ticketMedio: number; porForma: Partial<Record<Forma, number>>;
  produtos: { produto: string; unidade: Unidade; quantidade: number; receita: number }[];
}

/** Chama a API. 204 vira null; erros (RFC 7807) viram Error com mensagem legível. */
export async function api<T>(caminho: string, metodo = 'GET', corpo?: unknown): Promise<T> {
  let r: Response;
  try {
    r = await fetch('/api' + caminho, {
      method: metodo,
      headers: { 'Content-Type': 'application/json' },
      body: corpo === undefined ? undefined : JSON.stringify(corpo),
    });
  } catch {
    throw new Error('Sem conexão com o servidor');
  }
  if (r.status === 204) return null as T;
  const dados = await r.json().catch(() => null);
  if (!r.ok) {
    const campos = dados?.campos
      ? ': ' + Object.entries(dados.campos).map(([k, v]) => `${k} ${v}`).join('; ')
      : '';
    throw new Error((dados?.detail || `Erro ${r.status}`) + campos);
  }
  return dados as T;
}
