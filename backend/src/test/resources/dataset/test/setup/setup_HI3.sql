-- =============================================================================
-- I-Need - Dataset di TEST - setup_HI3.sql (TC_GM_1.9, scelta HI3)
-- Eseguire sul dataset della suite TC_GM_1, prima del test case. Porta la fine
-- della disponibilità di AL-2027-0005 (Paolo Ferri) al 31/05/2027, così che non
-- copra il periodo di RA-2027-0001: l'unico Host idoneo è Emanuele Russo.
-- =============================================================================
UPDATE alloggio
   SET data_fine_disponibilita = '2027-05-31'
 WHERE codice = 'AL-2027-0005';
