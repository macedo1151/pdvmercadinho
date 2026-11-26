import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { api, type Caixa, type Produto, type Venda } from '../api';
import { brl, lerEntrada, numero, qtd } from '../lib/format';
import { Modal } from '../Modal';
import { PagamentoModal, type Pagamento } from './Pagamento';

type Janela = 'busca' | 'pagar' | 'item' | 'fechar' | null;

export function Frente() {
  const [caixa, setCaixa] = useState<Caixa | null | undefined>(undefined);
  const [venda, setVenda] = useState<Venda | null>(null);
  const [janela, setJanela] = useState<Janela>(null);
  const [texto, setTexto] = useState('');
  const [aviso, setAviso] = useState<{ msg: string; erro?: boolean } | null>(null);
  const vendaRef = useRef<Venda | null>(null);
  const campo = useRef<HTMLInputElement>(null);
  // o leitor é mais rápido que o servidor: as operações entram numa fila e saem na ordem
  const fila = useRef<Promise<unknown>>(Promise.resolve());

  const guardar = useCallback((v: Venda | null) => {
    vendaRef.current = v;
    setVenda(v);
  }, []);

  const enfileirar = useCallback((acao: () => Promise<void>) => {
    const proxima = fila.current.then(async () => {
      try {
        await acao();
      } catch (e) {
        setAviso({ msg: (e as Error).message, erro: true });
      }
    });
    fila.current = proxima;
    return proxima;
  }, []);

  useEffect(() => {
    void enfileirar(async () => {
      setCaixa(await api<Caixa | null>('/caixa/atual'));
      guardar(await api<Venda | null>('/vendas/atual'));
    });
  }, [enfileirar, guardar]);

  useEffect(() => {
    if (!janela) campo.current?.focus();
  }, [janela, caixa]);

  const lancar = (corpo: { codigo?: string; produtoId?: number; quantidade: number | null }) =>
    enfileirar(async () => {
      setAviso(null);
      const nova = !vendaRef.current;
      const atual = vendaRef.current ?? await api<Venda>('/vendas', 'POST');
      guardar(atual);
      try {
        guardar(await api<Venda>(`/vendas/${atual.id}/itens`, 'POST', corpo));
      } catch (e) {
        // o primeiro item foi recusado: não deixa uma venda vazia aberta, que impediria fechar o caixa
        if (nova) {
          await api(`/vendas/${atual.id}/cancelar`, 'POST');
          guardar(null);
        }
        throw e;
      }
    });

  const enviarCodigo = (e: FormEvent) => {
    e.preventDefault();
    const entrada = lerEntrada(texto);
    setTexto('');
    if (entrada) void lancar(entrada);
    else if (texto.trim()) setAviso({ msg: `Entrada inválida: ${texto}`, erro: true });
  };

  const abrirPagamento = () =>
    // espera os itens em andamento para cobrar o total certo
    void fila.current.then(() => {
      if (vendaRef.current && vendaRef.current.total > 0) setJanela('pagar');
    });

  const cancelarVenda = () => {
    if (!vendaRef.current || !confirm('Cancelar a venda inteira?')) return;
    void enfileirar(async () => {
      await api(`/vendas/${vendaRef.current!.id}/cancelar`, 'POST');
      guardar(null);
      setAviso({ msg: 'Venda cancelada' });
    });
  };

  const finalizar = async (pagamentos: Pagamento[]) => {
    const fim = await api<Venda>(`/vendas/${vendaRef.current!.id}/finalizar`, 'POST', { pagamentos });
    guardar(null);
    setJanela(null);
    setAviso({ msg: `Venda concluída. Troco: ${brl(fim.troco)}` });
    setCaixa(await api<Caixa | null>('/caixa/atual'));
  };

  const teclas = useRef<Record<string, () => void>>({});
  teclas.current = {
    F2: () => setJanela('busca'),
    F4: abrirPagamento,
    F8: () => vendaRef.current && setJanela('item'),
    F9: cancelarVenda,
    F10: () => setJanela('fechar'),
  };
  useEffect(() => {
    const tecla = (e: KeyboardEvent) => {
      const acao = teclas.current[e.key];
      if (!acao) return;
      e.preventDefault();
      if (caixa && !document.querySelector('.overlay')) acao();
    };
    window.addEventListener('keydown', tecla);
    return () => window.removeEventListener('keydown', tecla);
  }, [caixa]);

  const fechar = useCallback(() => setJanela(null), []);

  if (caixa === undefined) return <p>{aviso?.msg ?? 'Carregando…'}</p>;

  if (caixa === null) {
    return (
      <section className="caixa-fechado">
        <h1>Caixa fechado</h1>
        {aviso && <p role="status" className={aviso.erro ? 'erro' : 'ok'}>{aviso.msg}</p>}
        <FormValor rotulo="Troco inicial" botao="Abrir caixa" onValor={v => enfileirar(async () => {
          setCaixa(await api<Caixa>('/caixa/abrir', 'POST', { valorAbertura: v }));
          setAviso(null);
        })} />
      </section>
    );
  }

  const itens = venda?.itens ?? [];
  return (
    <section>
      <form onSubmit={enviarCodigo}>
        <input ref={campo} className="codigo" aria-label="Código" autoComplete="off" value={texto}
          placeholder="Leia o código ou digite quantidade*código" onChange={e => setTexto(e.target.value)} />
      </form>
      {aviso && <p role="status" className={aviso.erro ? 'erro' : 'ok'}>{aviso.msg}</p>}
      <table>
        <thead><tr><th>#</th><th>Produto</th><th className="num">Qtd</th><th className="num">Unitário</th><th className="num">Total</th></tr></thead>
        <tbody>
          {itens.map((i, n) => (
            <tr key={i.id} className={i.cancelado ? 'cancelado' : ''}>
              <td>{n + 1}</td><td>{i.produto}</td><td className="num">{qtd(i.quantidade)} {i.unidade}</td>
              <td className="num">{brl(i.precoUnitario)}</td><td className="num">{brl(i.total)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      <div className="total"><span>Total</span><strong data-testid="total">{brl(venda?.total ?? 0)}</strong></div>
      <div className="atalhos">
        <button onClick={() => teclas.current.F2!()} className="sec">F2 Buscar</button>
        <button onClick={abrirPagamento}>F4 Pagar</button>
        <button onClick={() => teclas.current.F8!()} className="sec">F8 Cancelar item</button>
        <button onClick={cancelarVenda} className="sec">F9 Cancelar venda</button>
        <button onClick={() => setJanela('fechar')} className="sec">F10 Fechar caixa</button>
      </div>

      {janela === 'busca' && <Busca onClose={fechar} onEscolher={(p, quantidade) => {
        fechar();
        void lancar({ produtoId: p.id, quantidade });
      }} />}
      {janela === 'pagar' && venda && <PagamentoModal total={venda.total} onClose={fechar} onConcluir={finalizar} />}
      {janela === 'item' && venda && (
        <Modal titulo="Cancelar item" onClose={fechar}>
          <FormValor rotulo="Número do item" botao="Cancelar item" onValor={n => {
            const item = venda.itens[n - 1];
            fechar();
            return enfileirar(async () => {
              if (!item || item.cancelado) throw new Error('Item inexistente ou já cancelado');
              guardar(await api<Venda>(`/vendas/${venda.id}/itens/${item.id}`, 'DELETE'));
            });
          }} />
        </Modal>
      )}
      {janela === 'fechar' && (
        <Modal titulo="Fechar caixa" onClose={fechar}>
          <FormValor rotulo="Dinheiro contado na gaveta" botao="Fechar caixa" onValor={v => {
            fechar();
            return enfileirar(async () => {
              const r = await api<Caixa>('/caixa/fechar', 'POST', { valorContado: v });
              setCaixa(null);
              setAviso({ msg: `Esperado ${brl(r.dinheiroEsperado)}, diferença ${brl(r.diferenca ?? 0)}` });
            });
          }} />
        </Modal>
      )}
    </section>
  );
}

function FormValor({ rotulo, botao, onValor }: { rotulo: string; botao: string; onValor: (v: number) => unknown }) {
  const [valor, setValor] = useState('');
  return (
    <form onSubmit={e => {
      e.preventDefault();
      const v = numero(valor);
      if (!Number.isNaN(v)) void onValor(v);
    }}>
      <label>{rotulo}<input autoFocus inputMode="decimal" value={valor} onChange={e => setValor(e.target.value)} /></label>
      <button>{botao}</button>
    </form>
  );
}

/** Busca por nome: setas escolhem, Enter lança. */
function Busca({ onClose, onEscolher }: { onClose: () => void; onEscolher: (p: Produto, quantidade: number | null) => void }) {
  const [produtos, setProdutos] = useState<Produto[]>([]);
  const [termo, setTermo] = useState('');
  const [peso, setPeso] = useState('');
  const [posicao, setPosicao] = useState(0);
  const [erro, setErro] = useState('');

  useEffect(() => {
    api<Produto[]>('/produtos').then(setProdutos, e => setErro(e.message));
  }, []);

  const lista = produtos.filter(p => p.nome.toLowerCase().includes(termo.toLowerCase())).slice(0, 10);

  const enviar = (e: FormEvent) => {
    e.preventDefault();
    const p = lista[posicao];
    if (!p) return;
    const quantidade = peso.trim() === '' ? null : numero(peso);
    if (quantidade !== null && !(quantidade > 0)) return setErro('Quantidade inválida');
    if (p.unidade === 'KG' && quantidade === null) return setErro('Informe o peso em kg');
    onEscolher(p, quantidade);
  };

  return (
    <Modal titulo="Buscar produto" onClose={onClose}>
      <form onSubmit={enviar} onKeyDown={e => {
        if (e.key === 'ArrowDown') { e.preventDefault(); setPosicao(i => Math.min(i + 1, lista.length - 1)); }
        if (e.key === 'ArrowUp') { e.preventDefault(); setPosicao(i => Math.max(i - 1, 0)); }
      }}>
        <label>Nome<input autoFocus value={termo} onChange={e => { setTermo(e.target.value); setPosicao(0); }} /></label>
        <label>Quantidade ou peso em kg<input inputMode="decimal" value={peso} onChange={e => setPeso(e.target.value)} /></label>
        <ul>
          {lista.map((p, i) => (
            <li key={p.id} className={i === posicao ? 'ativo' : ''} onClick={() => setPosicao(i)}>
              <span>{p.nome}</span><span>{brl(p.preco)}/{p.unidade}</span>
            </li>
          ))}
        </ul>
        {erro && <p role="alert" className="erro">{erro}</p>}
        <button>Lançar (Enter)</button>
      </form>
    </Modal>
  );
}
