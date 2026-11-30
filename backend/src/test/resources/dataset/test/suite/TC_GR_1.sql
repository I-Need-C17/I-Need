-- =============================================================================
-- I-Need - Dataset di TEST - Suite TC_GR_1
-- Eseguire dopo 00_reset.sql e 01_dataset_comune.sql (TCS §2.5).
-- UC_GR_1: Marco Rossi (U-GUEST-01) non ha richieste, proposte pendenti o convivenze (scelta SG1).
--   RA-2027-0001 è assente: la registra il test case valido (TC_GR_1.8, SC_GR_1).
--   L'alloggio di Emanuele Russo non è citato dalla TCS per questa suite: è
--   incluso perché non interviene nei frame di TC_GR_1.
-- =============================================================================

-- Alloggio di Emanuele Russo (TCS §2.5: assente solo nel dataset di TC_GA_1).
INSERT INTO alloggio (codice, indirizzo, tipologia, data_inizio_disponibilita, data_fine_disponibilita, stato, host_id, area_geografica_id) VALUES
    ('AL-2027-0001', 'Via Ripa di Porta Ticinese 25', 'Stanza singola in appartamento condiviso', '2027-02-01', '2027-06-30', 'DISPONIBILE', 'U-HOST-01', 'AG-MI-NAVIGLI');
