import { useState, type FormEvent } from 'react';
import { api, type Forma, type Relatorio } from '../api';
import { brl, FORMAS, qtd } from '../lib/format';

const hoje = () => new Date().toLocaleDateString('sv-SE'); // AAAA-MM-DD no fuso do navegador

export function Relatorios() {
  const [de, setDe] = useState(hoje);
  const [ate, setAte] = useState(hoje);
  const [r, setR] = useState<Relatorio | null>(null);
  const [erro, setErro] = useState('');

  const buscar = async (e: FormEvent) => {
    e.preventDefault();
    try {
      setErro('');
      setR(await api<Relatorio>(`/relatorios/vendas?de=${de}&ate=${ate}`));
    } catch (ex) {
      setR(null);
      setErro((ex as Error).message);
    }
  };

  return (
    <section>
      <form className="linha" onSubmit={buscar}>
        <label>De<input type="date" required value={de} onChange={e => setDe(e.target.value)} /></label>
        <label>Até<input type="date" required value={ate} onChange={e => setAte(e.target.value)} /></label>
        <button>Consultar</button>
      </form>
      {erro && <p role="alert" className="erro">{erro}</p>}
      {r && (
        <>
          <p className="grande">{r.vendas} vendas · {brl(r.faturamento)} · ticket médio {brl(r.ticketMedio)}</p>
          <p>{Object.entries(r.porForma).map(([f, v]) => `${FORMAS[f as Forma]}: ${brl(v)}`).join(' · ')}</p>
          <table>
            <thead><tr><th>Produto</th><th className="num">Quantidade</th><th className="num">Receita</th></tr></thead>
            <tbody>
              {r.produtos.map((p, i) => (
                <tr key={i}><td>{p.produto}</td><td className="num">{qtd(p.quantidade)} {p.unidade}</td><td className="num">{brl(p.receita)}</td></tr>
              ))}
            </tbody>
          </table>
        </>
      )}
    </section>
  );
}
