-- =============================================================================
-- I-Need - Dataset di TEST - setup_IP2.sql (TC_GM_1.4, scelta IP2)
-- Eseguire sul dataset della suite TC_GM_1, dopo la visualizzazione della
-- graduatoria. Rende Emanuele Russo impegnato in un'altra proposta:
--   - RA-2027-0006 di Elena Conti passa a Milano - Navigli (01/03/2027 -
--     30/06/2027), area e periodo compatibili con AL-2027-0001;
--   - registra PA-2027-0009 IN_ATTESA_RISPOSTA tra Emanuele Russo ed Elena Conti.
-- =============================================================================
UPDATE richiesta_abitativa
   SET area_geografica_id = 'AG-MI-NAVIGLI'
 WHERE codice = 'RA-2027-0006';

INSERT INTO proposta_abbinamento (codice, stato, esito_host, esito_guest, host_id, richiesta_id, operator_id) VALUES
    ('PA-2027-0009', 'IN_ATTESA_RISPOSTA', 'IN_ATTESA', 'IN_ATTESA', 'U-HOST-01', 'RA-2027-0006', 'U-OP-01');
