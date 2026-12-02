package it.unisa.ineed.abitazione;

import java.util.List;

public class DatiAlloggioNonValidiException extends RuntimeException {

    public DatiAlloggioNonValidiException(List<String> errori) {
        super(String.join(" ", errori));
    }
}
