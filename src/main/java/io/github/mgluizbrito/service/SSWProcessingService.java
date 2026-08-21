package io.github.mgluizbrito.service;

import io.github.mgluizbrito.auto.SSWSession;
import io.github.mgluizbrito.model.Ctrc;
import io.github.mgluizbrito.model.User;

public class SSWProcessingService implements Runnable {

    private final Ctrc ctrc;
    private final User user;
    private final boolean headless;
    private final int delay;

    public SSWProcessingService(Ctrc ctrc, User user, boolean headless, int delay) {
        this.ctrc = ctrc;
        this.user = user;
        this.headless = headless;
        this.delay = delay;
    }

    @Override
    public void run() {

        try (SSWSession ssw = new SSWSession(headless, delay, user)) {

            ssw.downCtrc(ctrc);

        } catch (Exception e) {
            throw new RuntimeException("Erro ao processar CTRC " + ctrc.fullCTRC(), e);
        }

    }
}
