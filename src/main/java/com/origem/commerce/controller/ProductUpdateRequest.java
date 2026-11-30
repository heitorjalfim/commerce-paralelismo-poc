package com.origem.commerce.controller;

public record ProductUpdateRequest(
        String nome,
        Integer estoque
) {}