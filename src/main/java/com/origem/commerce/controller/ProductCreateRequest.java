package com.origem.commerce.controller;

public record ProductCreateRequest(
        String nome,
        Integer estoque
) {}