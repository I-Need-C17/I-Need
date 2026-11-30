-- =============================================================================
-- I-Need - Dataset di TEST - Suite TC_GC_1
-- Eseguire dopo 00_reset.sql e 01_dataset_comune.sql (TCS §2.5).
-- UC_GC_1: convivenze CV-2027-0001 e CV-2027-0002 ATTIVA, CV-2026-0001 CONCLUSA (dataset comune).
--   L'alloggio di Emanuele Russo e la richiesta di Marco Rossi non sono citati dalla
--   TCS per questa suite: sono inclusi perché non generano convivenze.
-- =============================================================================

-- Alloggio di Emanuele Russo (TCS §2.5: assente solo nel dataset di TC_GA_1).
INSERT INTO alloggio (codice, indirizzo, tipologia, data_inizio_disponibilita, data_fine_disponibilita, stato, host_id, area_geografica_id) VALUES
    ('AL-2027-0001', 'Via Ripa di Porta Ticinese 25', 'Stanza singola in appartamento condiviso', '2027-02-01', '2027-06-30', 'DISPONIBILE', 'U-HOST-01', 'AG-MI-NAVIGLI');

-- Richiesta di Marco Rossi (TCS §2.5: assente solo nel dataset di TC_GR_1).
INSERT INTO richiesta_abitativa (codice, data_inizio_permanenza, data_fine_permanenza, stato, guest_id, area_geografica_id) VALUES
    ('RA-2027-0001', '2027-02-01', '2027-06-30', 'ATTIVA', 'U-GUEST-01', 'AG-MI-NAVIGLI');
