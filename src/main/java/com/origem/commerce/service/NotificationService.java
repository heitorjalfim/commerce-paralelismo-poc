package com.origem.commerce.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    @Async 
    public void enviarNotificacaoVenda(Long produtoId) {
        try {
            System.out.println("[FILA ASSINCRONA] iniciando envio de e-mail ao artesão para o produto de id: " + produtoId);
            Thread.sleep(3000); 
            System.out.println("[FILA ASSINCRONA] e-mail enviado com sucesso");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}