package io.github.mgluizbrito.model;

public record CtrcResult(
        Ctrc ctrc,
        CtrcStatus status,
        String message
) {
    public static CtrcResult success(Ctrc ctrc, String message) {
        return new CtrcResult(ctrc, CtrcStatus.BAIXADO, message != null && !message.isBlank() ? message : "Baixado com sucesso");
    }

    public static CtrcResult error(Ctrc ctrc, String errorMessage) {
        return new CtrcResult(ctrc, CtrcStatus.ERRO, errorMessage);
    }

    public static CtrcResult cancelled(Ctrc ctrc) {
        return new CtrcResult(ctrc, CtrcStatus.CANCELADO, "Execução cancelada pelo usuário");
    }
}
