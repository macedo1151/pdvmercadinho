import { useEffect, type ReactNode } from 'react';

export function Modal({ titulo, onClose, children }: { titulo: string; onClose: () => void; children: ReactNode }) {
  useEffect(() => {
    const tecla = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    window.addEventListener('keydown', tecla);
    return () => window.removeEventListener('keydown', tecla);
  }, [onClose]);

  return (
    <div className="overlay">
      <div className="modal" role="dialog" aria-label={titulo}>
        <header><h2>{titulo}</h2><button type="button" className="sec" onClick={onClose}>Fechar (Esc)</button></header>
        {children}
      </div>
    </div>
  );
}
