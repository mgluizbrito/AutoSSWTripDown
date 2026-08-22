package io.github.mgluizbrito.model;

public enum CtrcStatus {
    PENDENTE("Pendente"),
    PROCESSANDO("Processando..."),
    BAIXADO("Baixado ✓"),
    ERRO("Erro"),
    CANCELADO("Cancelado");

    private final String description;

    CtrcStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
