package io.github.mgluizbrito.model;

import java.util.function.Consumer;

public record Ctrc(
        String fullCTRC,
        String unit,
        String number,
        String senderTradeName,
        String receivedBy,
        String relationship,
        String document,
        String city
) {
}
