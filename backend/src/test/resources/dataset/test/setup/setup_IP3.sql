-- =============================================================================
-- I-Need - Dataset di TEST - setup_IP3.sql (TC_GM_1.5, scelta IP3)
-- Eseguire sul dataset della suite TC_GM_1, dopo la visualizzazione della
-- graduatoria. Rende Marco Rossi destinatario di un'altra proposta pendente:
-- registra PA-2027-0010 IN_ATTESA_RISPOSTA tra Paolo Ferri e Marco Rossi
-- (richiesta RA-2027-0001). Emanuele Russo resta libero.
-- =============================================================================
INSERT INTO proposta_abbinamento (codice, stato, esito_host, esito_guest, host_id, richiesta_id, operator_id) VALUES
    ('PA-2027-0010', 'IN_ATTESA_RISPOSTA', 'IN_ATTESA', 'IN_ATTESA', 'U-HOST-05', 'RA-2027-0001', 'U-OP-01');
