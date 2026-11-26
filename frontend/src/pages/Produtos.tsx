import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { api, type Produto } from '../api';
import { brl, numero, qtd } from '../lib/format';
import { Modal } from '../Modal';

export function Produtos() {
  const [lista, setLista] = useState<Produto[]>([]);
  const [erro, setErro] = useState('');
  const [editando, setEditando] = useState<Produto | 'novo' | null>(null);
  const [entrada, setEntrada] = useState<Produto | null>(null);

  const carregar = useCallback(
    () => api<Produto[]>('/produtos').then(setLista, e => setErro(e.message)), []);
  useEffect(() => { void carregar(); }, [carregar]);

  const executar = async (acao: () => Promise<unknown>) => {
    try {
      setErro('');
      await acao();
      setEditando(null);
      setEntrada(null);
      await carregar();
    } catch (e) {
      setErro((e as Error).message);
    }
  };

  return (
    <section>
      <button onClick={() => setEditando('novo')}>Novo produto</button>
      {erro && !editando && !entrada && <p role="alert" className="erro">{erro}</p>}
      <table>
        <thead><tr><th>Produto</th><th>Código</th><th className="num">Preço</th><th className="num">Estoque</th><th /></tr></thead>
        <tbody>
          {lista.map(p => (
            <tr key={p.id} className={p.abaixoDoMinimo ? 'alerta' : ''}>
              <td>{p.nome}</td>
              <td>{p.codigoBarras ?? ''}{p.codigoBalanca ? ` (balança ${p.codigoBalanca})` : ''}</td>
              <td className="num">{brl(p.preco)}/{p.unidade}</td>
              <td className="num">{qtd(p.estoqueAtual)}{p.abaixoDoMinimo ? ' (repor)' : ''}</td>
              <td className="num">
                <button className="sec" onClick={() => setEntrada(p)}>Entrada</button>{' '}
                <button className="sec" onClick={() => setEditando(p)}>Editar</button>{' '}
                <button className="sec" onClick={() => confirm(`Desativar ${p.nome}?`) && void executar(() => api(`/produtos/${p.id}`, 'DELETE'))}>Desativar</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {editando && <FormProduto produto={editando === 'novo' ? null : editando} erro={erro}
        onClose={() => { setEditando(null); setErro(''); }}
        onSalvar={corpo => executar(() => editando === 'novo'
          ? api('/produtos', 'POST', corpo)
          : api(`/produtos/${editando.id}`, 'PUT', corpo))} />}
      {entrada && (
        <Modal titulo={`Entrada de ${entrada.nome}`} onClose={() => { setEntrada(null); setErro(''); }}>
          <form onSubmit={e => {
            e.preventDefault();
            const quantidade = numero(String(new FormData(e.currentTarget).get('quantidade')));
            if (quantidade > 0) void executar(() => api(`/produtos/${entrada.id}/entrada`, 'POST', { quantidade }));
          }}>
            <label>Quantidade ({entrada.unidade})<input name="quantidade" autoFocus inputMode="decimal" /></label>
            {erro && <p role="alert" className="erro">{erro}</p>}
            <button>Registrar</button>
          </form>
        </Modal>
      )}
    </section>
  );
}

function FormProduto({ produto, erro, onClose, onSalvar }: {
  produto: Produto | null; erro: string; onClose: () => void; onSalvar: (corpo: object) => void;
}) {
  const enviar = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const dados = new FormData(e.currentTarget);
    const v = (campo: string) => String(dados.get(campo) ?? '').trim();
    onSalvar({
      nome: v('nome'),
      codigoBarras: v('codigoBarras') || null,
      codigoBalanca: v('codigoBalanca') || null,
      unidade: produto?.unidade ?? v('unidade'),
      preco: numero(v('preco')) || null,
      estoqueMinimo: numero(v('estoqueMinimo') || '0'),
      estoqueInicial: produto ? null : numero(v('estoqueInicial') || '0'),
    });
  };
  const decimal = (v?: number) => (v === undefined ? '' : String(v).replace('.', ','));
  return (
    <Modal titulo={produto ? 'Editar produto' : 'Novo produto'} onClose={onClose}>
      <form onSubmit={enviar}>
        <label>Nome<input name="nome" required autoFocus defaultValue={produto?.nome} /></label>
        <label>Código de barras<input name="codigoBarras" defaultValue={produto?.codigoBarras ?? ''} /></label>
        <label>Código de balança (5 dígitos, só KG)<input name="codigoBalanca" defaultValue={produto?.codigoBalanca ?? ''} /></label>
        <label>Unidade
          <select name="unidade" disabled={!!produto} defaultValue={produto?.unidade ?? 'UN'}>
            <option>UN</option><option>KG</option>
          </select>
        </label>
        <label>Preço<input name="preco" required inputMode="decimal" defaultValue={decimal(produto?.preco)} /></label>
        <label>Estoque mínimo<input name="estoqueMinimo" inputMode="decimal" defaultValue={decimal(produto?.estoqueMinimo)} /></label>
        {!produto && <label>Estoque inicial<input name="estoqueInicial" inputMode="decimal" /></label>}
        {erro && <p role="alert" className="erro">{erro}</p>}
        <button>Salvar</button>
      </form>
    </Modal>
  );
}
