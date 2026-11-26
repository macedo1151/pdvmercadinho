import { useState, type FormEvent, type KeyboardEvent } from 'react';
import type { Forma } from '../api';
import { brl, FORMAS, numero } from '../lib/format';
import { Modal } from '../Modal';

export interface Pagamento { forma: Forma; valor: number; valorRecebido: number | null }

const ATALHOS: Record<string, Forma> = { d: 'DINHEIRO', p: 'PIX', b: 'DEBITO', c: 'CREDITO' };
const centavos = (v: number) => Math.round(v * 100);

interface Props {
  total: number;
  onConcluir: (pagamentos: Pagamento[]) => Promise<void>;
  onClose: () => void;
}

/** Junta os pagamentos até cobrir o total e então finaliza a venda de uma vez. */
export function PagamentoModal({ total, onConcluir, onClose }: Props) {
  const [pagamentos, setPagamentos] = useState<Pagamento[]>([]);
  const [forma, setForma] = useState<Forma>('DINHEIRO');
  const [valor, setValor] = useState('');
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(false);

  const falta = (centavos(total) - pagamentos.reduce((s, p) => s + centavos(p.valor), 0)) / 100;

  const atalho = (e: KeyboardEvent) => {
    const escolhida = ATALHOS[e.key.toLowerCase()];
    if (escolhida && !e.ctrlKey && !e.altKey && !e.metaKey) {
      e.preventDefault();
      setForma(escolhida);
    }
  };

  const enviar = async (e: FormEvent) => {
    e.preventDefault();
    if (enviando) return;
    // vazio = o que falta; em dinheiro, um valor maior gera troco
    const informado = valor.trim() === '' ? falta : numero(valor);
    if (!(informado > 0)) return setErro('Valor inválido');
    if (forma !== 'DINHEIRO' && centavos(informado) > centavos(falta)) return setErro('Só há troco em dinheiro');
    const abate = Math.min(informado, falta);
    const lista = [...pagamentos, { forma, valor: abate, valorRecebido: forma === 'DINHEIRO' ? informado : null }];
    setErro('');
    setValor('');
    if (centavos(abate) < centavos(falta)) return setPagamentos(lista);
    setEnviando(true);
    try {
      await onConcluir(lista);
    } catch (ex) {
      setErro((ex as Error).message);
      setEnviando(false);
    }
  };

  const recebido = numero(valor);
  return (
    <Modal titulo="Pagamento" onClose={onClose}>
      <p className="grande">Falta {brl(falta)}</p>
      {pagamentos.map((p, i) => <div key={i}>{FORMAS[p.forma]}: {brl(p.valor)}</div>)}
      <form onSubmit={enviar}>
        <div className="formas">
          {(Object.keys(FORMAS) as Forma[]).map(f => (
            <button type="button" key={f} className={f === forma ? '' : 'sec'} aria-pressed={f === forma}
              onClick={() => setForma(f)}>
              {FORMAS[f]} ({Object.keys(ATALHOS).find(k => ATALHOS[k] === f)!.toUpperCase()})
            </button>
          ))}
        </div>
        <label>Valor (Enter para o restante)
          <input autoFocus inputMode="decimal" value={valor} onKeyDown={atalho} onChange={e => setValor(e.target.value)} />
        </label>
        {forma === 'DINHEIRO' && recebido > falta && <p className="grande">Troco: {brl(recebido - falta)}</p>}
        {erro && <p role="alert" className="erro">{erro}</p>}
        <button disabled={enviando}>Confirmar (Enter)</button>
      </form>
    </Modal>
  );
}
