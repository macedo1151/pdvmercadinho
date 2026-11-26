import { lerEntrada, numero } from './format';

describe('numero', () => {
  it('aceita vírgula e ponto', () => {
    expect(numero('1.234,56')).toBe(1234.56);
    expect(numero('12.5')).toBe(12.5);
    expect(numero('abc')).toBeNaN();
    expect(numero('')).toBeNaN();
  });
});

describe('lerEntrada', () => {
  it('separa quantidade e código', () => {
    expect(lerEntrada('7890000000017')).toEqual({ codigo: '7890000000017', quantidade: null });
    expect(lerEntrada('0,350*00001')).toEqual({ codigo: '00001', quantidade: 0.35 });
  });
  it('recusa entrada inválida', () => {
    for (const t of ['', 'abc', '0*123', '2*3*123', '*123']) expect(lerEntrada(t)).toBeNull();
  });
});
