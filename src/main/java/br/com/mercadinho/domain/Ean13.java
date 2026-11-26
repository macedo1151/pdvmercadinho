package br.com.mercadinho.domain;

/** Dígito verificador do código de barras EAN-13. */
public final class Ean13 {

    private Ean13() {
    }

    public static boolean valido(String codigo) {
        return codigo != null && codigo.matches("[0-9]{13}")
                && digito(codigo.substring(0, 12)) == codigo.charAt(12) - '0';
    }

    /** Recebe os 12 primeiros dígitos e devolve o código completo. */
    public static String completar(String doze) {
        return doze + digito(doze);
    }

    private static int digito(String doze) {
        int soma = 0;
        for (int i = 0; i < 12; i++) {
            soma += (doze.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        }
        return (10 - soma % 10) % 10;
    }
}
