import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Frente } from './Frente';

afterEach(() => { cleanup(); vi.unstubAllGlobals(); });

const json = (corpo: unknown, status = 200) =>
  new Response(status === 204 ? null : JSON.stringify(corpo), { status });

function servidorFalso() {
  const chamadas: { url: string; corpo?: unknown }[] = [];
  const item = { id: 1, produto: 'Leite', unidade: 'UN', quantidade: 2, precoUnitario: 5.29, total: 10.58, cancelado: false };
  vi.stubGlobal('fetch', vi.fn(async (url: string, init: RequestInit) => {
    chamadas.push({ url: `${init.method} ${url}`, corpo: init.body ? JSON.parse(String(init.body)) : undefined });
    if (url === '/api/caixa/atual') return json({ operador: 'ana' });
    if (url === '/api/vendas/atual') return json(null, 204);
    if (url === '/api/vendas') return json({ id: 7, itens: [], total: 0 }, 201);
    if (url.endsWith('/itens')) return json({ id: 7, itens: [item], total: 10.58 }, 201);
    if (url.endsWith('/finalizar')) return json({ id: 7, itens: [item], total: 10.58, troco: 9.42 });
    throw new Error('chamada inesperada ' + url);
  }));
  return chamadas;
}

it('faz uma venda inteira só pelo teclado', async () => {
  const chamadas = servidorFalso();
  const user = userEvent.setup();
  render(<Frente />);

  const campo = await screen.findByLabelText('Código');
  await user.type(campo, '2*7890000000031{Enter}');
  await waitFor(() => expect(screen.getByTestId('total')).toHaveTextContent('10,58'));

  await user.keyboard('{F4}');
  await screen.findByRole('dialog', { name: 'Pagamento' });
  await user.keyboard('20{Enter}');

  expect(await screen.findByRole('status')).toHaveTextContent('Troco: R$ 9,42');
  expect(chamadas.find(c => c.url.endsWith('/itens'))?.corpo).toEqual({ codigo: '7890000000031', quantidade: 2 });
  expect(chamadas.find(c => c.url.endsWith('/finalizar'))?.corpo).toEqual({
    pagamentos: [{ forma: 'DINHEIRO', valor: 10.58, valorRecebido: 20 }],
  });
});

it('troca a forma pelo atalho e divide o pagamento', async () => {
  const chamadas = servidorFalso();
  const user = userEvent.setup();
  render(<Frente />);
  await user.type(await screen.findByLabelText('Código'), '7890000000031{Enter}');
  await waitFor(() => expect(screen.getByTestId('total')).toHaveTextContent('10,58'));

  await user.keyboard('{F4}');
  await screen.findByRole('dialog', { name: 'Pagamento' });
  await user.keyboard('p5{Enter}');
  await user.keyboard('d{Enter}');

  await screen.findByText(/Venda concluída/);
  expect(chamadas.find(c => c.url.endsWith('/finalizar'))?.corpo).toEqual({
    pagamentos: [
      { forma: 'PIX', valor: 5, valorRecebido: null },
      { forma: 'DINHEIRO', valor: 5.58, valorRecebido: 5.58 },
    ],
  });
});

it('não deixa venda vazia quando o primeiro código é recusado', async () => {
  const chamadas: string[] = [];
  vi.stubGlobal('fetch', vi.fn(async (url: string, init: RequestInit) => {
    chamadas.push(`${init.method} ${url}`);
    if (url === '/api/caixa/atual') return json({ operador: 'ana' });
    if (url === '/api/vendas/atual') return json(null, 204);
    if (url === '/api/vendas') return json({ id: 7, itens: [], total: 0 }, 201);
    if (url.endsWith('/itens')) return json({ detail: 'Produto não encontrado' }, 404);
    return json({ id: 7, itens: [], total: 0 });
  }));
  const user = userEvent.setup();
  render(<Frente />);
  await user.type(await screen.findByLabelText('Código'), '123456{Enter}');

  expect(await screen.findByRole('status')).toHaveTextContent('Produto não encontrado');
  expect(chamadas).toContain('POST /api/vendas/7/cancelar');
});
