import { useEffect, useState } from 'react';
import { Frente } from './pages/Frente';
import { Produtos } from './pages/Produtos';
import { Relatorios } from './pages/Relatorios';

const ABAS = { caixa: 'Frente de caixa', produtos: 'Produtos', relatorios: 'Relatórios' } as const;
type Aba = keyof typeof ABAS;

const lerAba = (): Aba => {
  const h = location.hash.slice(1);
  return h in ABAS ? (h as Aba) : 'caixa';
};

export function App() {
  const [aba, setAba] = useState(lerAba);
  useEffect(() => {
    const mudou = () => setAba(lerAba());
    window.addEventListener('hashchange', mudou);
    return () => window.removeEventListener('hashchange', mudou);
  }, []);

  return (
    <>
      <header className="topo">
        <strong>PDV Mercadinho</strong>
        <nav>
          {Object.entries(ABAS).map(([id, nome]) => (
            <a key={id} href={'#' + id} className={id === aba ? 'ativo' : ''}>{nome}</a>
          ))}
        </nav>
      </header>
      <main>
        {aba === 'caixa' && <Frente />}
        {aba === 'produtos' && <Produtos />}
        {aba === 'relatorios' && <Relatorios />}
      </main>
    </>
  );
}
