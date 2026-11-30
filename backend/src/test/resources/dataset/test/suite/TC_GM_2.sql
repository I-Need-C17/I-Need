-- =============================================================================
-- I-Need - Dataset di TEST - Suite TC_GM_2
-- Eseguire dopo 00_reset.sql e 01_dataset_comune.sql (TCS §2.5).
-- UC_GM_2: oltre al dataset comune contiene la proposta PA-2027-0006 (Emanuele Russo -
--   Marco Rossi, entrambi gli esiti IN_ATTESA). Ripristinare prima di ogni test case:
--   ogni risposta modifica le proposte condivise.
-- =============================================================================

-- Alloggio di Emanuele Russo (TCS §2.5: assente solo nel dataset di TC_GA_1).
INSERT INTO alloggio (codice, indirizzo, tipologia, data_inizio_disponibilita, data_fine_disponibilita, stato, host_id, area_geografica_id) VALUES
    ('AL-2027-0001', 'Via Ripa di Porta Ticinese 25', 'Stanza singola in appartamento condiviso', '2027-02-01', '2027-06-30', 'DISPONIBILE', 'U-HOST-01', 'AG-MI-NAVIGLI');

-- Richiesta di Marco Rossi (TCS §2.5: assente solo nel dataset di TC_GR_1).
INSERT INTO richiesta_abitativa (codice, data_inizio_permanenza, data_fine_permanenza, stato, guest_id, area_geografica_id) VALUES
    ('RA-2027-0001', '2027-02-01', '2027-06-30', 'ATTIVA', 'U-GUEST-01', 'AG-MI-NAVIGLI');

-- Proposta presente solo nel dataset di TC_GM_2 (TCS §2.5).
INSERT INTO proposta_abbinamento (codice, stato, esito_host, esito_guest, host_id, richiesta_id, operator_id) VALUES
    ('PA-2027-0006', 'IN_ATTESA_RISPOSTA', 'IN_ATTESA', 'IN_ATTESA', 'U-HOST-01', 'RA-2027-0001', 'U-OP-01');
