package com.origem.commerce.service;

/** O serviço de relatórios não respondeu (fora do ar, timeout ou resposta inválida). */
public class RelatorioIndisponivelException extends RuntimeException {

    public RelatorioIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
