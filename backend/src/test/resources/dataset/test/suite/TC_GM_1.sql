-- =============================================================================
-- I-Need - Dataset di TEST - Suite TC_GM_1
-- Eseguire dopo 00_reset.sql e 01_dataset_comune.sql (TCS §2.5).
-- UC_GM_1: RA-2027-0001 (Navigli) ha come Host idonei Emanuele Russo e Paolo Ferri (HI4);
--   Marta Verdi è esclusa perché impegnata in CV-2027-0001. Gli stati aggiuntivi
--   dei frame IP2, IP3 e HI3 si ottengono con gli script setup/setup_*.sql.
-- =============================================================================

-- Alloggio di Emanuele Russo (TCS §2.5: assente solo nel dataset di TC_GA_1).
INSERT INTO alloggio (codice, indirizzo, tipologia, data_inizio_disponibilita, data_fine_disponibilita, stato, host_id, area_geografica_id) VALUES
    ('AL-2027-0001', 'Via Ripa di Porta Ticinese 25', 'Stanza singola in appartamento condiviso', '2027-02-01', '2027-06-30', 'DISPONIBILE', 'U-HOST-01', 'AG-MI-NAVIGLI');

-- Richiesta di Marco Rossi (TCS §2.5: assente solo nel dataset di TC_GR_1).
INSERT INTO richiesta_abitativa (codice, data_inizio_permanenza, data_fine_permanenza, stato, guest_id, area_geografica_id) VALUES
    ('RA-2027-0001', '2027-02-01', '2027-06-30', 'ATTIVA', 'U-GUEST-01', 'AG-MI-NAVIGLI');
