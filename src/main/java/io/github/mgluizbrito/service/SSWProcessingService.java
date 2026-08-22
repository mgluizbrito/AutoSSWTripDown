package io.github.mgluizbrito.service;

import io.github.mgluizbrito.auto.SSWSession;
import io.github.mgluizbrito.model.Ctrc;
import io.github.mgluizbrito.model.CtrcResult;
import io.github.mgluizbrito.model.User;

public class SSWProcessingService {

    public static CtrcResult processSingleCtrc(Ctrc ctrc, User user, boolean headless, int delay) {
        try (SSWSession ssw = new SSWSession(headless, delay, user)) {
            return ssw.downCtrc(ctrc);
        } catch (Exception e) {
            return CtrcResult.error(ctrc, "Falha na inicialização do SSW: " + e.getMessage());
        }
    }
}
