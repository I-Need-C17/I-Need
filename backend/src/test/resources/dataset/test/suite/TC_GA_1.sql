-- =============================================================================
-- I-Need - Dataset di TEST - Suite TC_GA_1
-- Eseguire dopo 00_reset.sql e 01_dataset_comune.sql (TCS §2.5).
-- UC_GA_1: Emanuele Russo (U-HOST-01) non ha alloggi; AL-2027-0001 è assente perché
--   lo registra il test case valido (TC_GA_1.7, SC_GA_1).
-- =============================================================================

-- Richiesta di Marco Rossi (TCS §2.5: assente solo nel dataset di TC_GR_1).
INSERT INTO richiesta_abitativa (codice, data_inizio_permanenza, data_fine_permanenza, stato, guest_id, area_geografica_id) VALUES
    ('RA-2027-0001', '2027-02-01', '2027-06-30', 'ATTIVA', 'U-GUEST-01', 'AG-MI-NAVIGLI');
