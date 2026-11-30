-- =============================================================================
-- I-Need - Dataset DIMOSTRATIVO
-- Dati per usare e mostrare il sistema (ambiente di sviluppo o dimostrazione).
-- Separato dal dataset di test (backend/src/test/resources/dataset/test/):
-- persone, identificativi (U-DEMO-*) e dominio email (demo.ineed.example) sono
-- diversi; non va caricato sul database di test.
-- Eseguire dopo 00_reset.sql. Solo dati fittizi.
-- Password di tutti gli account dimostrativi: Demo.Ineed2027 (hash BCrypt).
--
-- Situazioni pronte per i cinque casi d'uso dell'MVP:
--   UC_GR_1  Irene Sala (Guest) non ha richieste, proposte o convivenze.
--   UC_GA_1  Silvia Rinaldi (Host) non ha ancora registrato un alloggio.
--   UC_GM_1  RA-2027-0101 di Matteo Colombo (Navigli): due Host idonei e liberi,
--            Anna Ferraro e Giorgio Testa. RA-2027-0104 di Alessia Fontana
--            (Isola): l'unico alloggio di zona è impegnato, nessun Host idoneo.
--   UC_GM_2  PA-2027-0101 Laura Marino - Federica Bruno, in attesa di entrambe
--            le risposte.
--   UC_GC_1  CV-2027-0101 ATTIVA (Franco Greco - Simone Gallo) e CV-2026-0101
--            CONCLUSA (Laura Marino - Alessia Fontana).
-- =============================================================================

-- -----------------------------------------------------------------------------
-- Aree geografiche (stesse zone degli scenari del RAD)
-- -----------------------------------------------------------------------------
INSERT INTO area_geografica (id_area, citta, zona) VALUES
    ('AG-MI-NAVIGLI',     'Milano', 'Navigli'),
    ('AG-MI-ISOLA',       'Milano', 'Isola'),
    ('AG-MI-CITTASTUDI',  'Milano', 'Città Studi');

-- -----------------------------------------------------------------------------
-- Utenti dimostrativi: 1 Operator, 5 Host, 5 Guest
-- -----------------------------------------------------------------------------
INSERT INTO utente_registrato (id_utente, nome, cognome, email, password, data_nascita, ruolo) VALUES
    ('U-DEMO-OP-01',    'Francesca', 'Leone',    'francesca.leone@demo.ineed.example', '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '1986-09-14', 'OPERATOR'),
    ('U-DEMO-HOST-01',  'Anna',      'Ferraro',  'anna.ferraro@demo.ineed.example',    '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '1958-02-03', 'HOST'),
    ('U-DEMO-HOST-02',  'Giorgio',   'Testa',    'giorgio.testa@demo.ineed.example',   '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '1975-11-19', 'HOST'),
    ('U-DEMO-HOST-03',  'Laura',     'Marino',   'laura.marino@demo.ineed.example',    '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '1983-06-25', 'HOST'),
    ('U-DEMO-HOST-04',  'Franco',    'Greco',    'franco.greco@demo.ineed.example',    '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '1961-04-08', 'HOST'),
    ('U-DEMO-HOST-05',  'Silvia',    'Rinaldi',  'silvia.rinaldi@demo.ineed.example',  '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '1990-01-30', 'HOST'),
    ('U-DEMO-GUEST-01', 'Matteo',    'Colombo',  'matteo.colombo@demo.ineed.example',  '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '2003-10-11', 'GUEST'),
    ('U-DEMO-GUEST-02', 'Federica',  'Bruno',    'federica.bruno@demo.ineed.example',  '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '2002-07-22', 'GUEST'),
    ('U-DEMO-GUEST-03', 'Simone',    'Gallo',    'simone.gallo@demo.ineed.example',    '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '1999-03-17', 'GUEST'),
    ('U-DEMO-GUEST-04', 'Alessia',   'Fontana',  'alessia.fontana@demo.ineed.example', '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '2001-12-05', 'GUEST'),
    ('U-DEMO-GUEST-05', 'Irene',     'Sala',     'irene.sala@demo.ineed.example',      '$2a$10$1GI/4O.DOKkgIi.7o00icOQP.P1psWzgUz4Aei8sE.ABN3ngM.Zym', '2004-05-28', 'GUEST');

-- -----------------------------------------------------------------------------
-- Questionario delle preferenze QP-01: stesso questionario unico del sistema
-- (stesse domande e opzioni del dataset di test, TCS §2.5).
-- -----------------------------------------------------------------------------
INSERT INTO questionario_preferenze (id_questionario) VALUES ('QP-01');

INSERT INTO domanda (id_domanda, testo, opzioni, questionario_id) VALUES
    ('D-01', 'Abitudine al fumo',
        '["Non fumatore", "Non fumatrice", "Fumatore solo all’esterno", "Fumatrice solo all’esterno", "Fumatore", "Fumatrice"]', 'QP-01'),
    ('D-02', 'Orari di quiete negli ambienti comuni',
        '["Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00", "Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00", "Nessuna preferenza sugli orari"]', 'QP-01'),
    ('D-03', 'Condivisione degli spazi comuni',
        '["Disponibile a condividere gli spazi comuni", "Preferisce un uso limitato degli spazi comuni"]', 'QP-01'),
    ('D-04', 'Descrivi le tue abitudini quotidiane in casa', '[]', 'QP-01'),
    ('D-05', 'Cosa ti aspetti dalla convivenza?',            '[]', 'QP-01');

-- -----------------------------------------------------------------------------
-- Questionari precompilati: 5 risposte per ciascuno dei 10 Host e Guest.
-- -----------------------------------------------------------------------------
INSERT INTO risposta (id_risposta, valore, convivente_id, domanda_id) VALUES
    -- Anna Ferraro (Host)
    ('R-U-DEMO-HOST-01-D-01', 'Non fumatrice', 'U-DEMO-HOST-01', 'D-01'),
    ('R-U-DEMO-HOST-01-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00', 'U-DEMO-HOST-01', 'D-02'),
    ('R-U-DEMO-HOST-01-D-03', 'Disponibile a condividere gli spazi comuni', 'U-DEMO-HOST-01', 'D-03'),
    ('R-U-DEMO-HOST-01-D-04', 'Sono un’insegnante in pensione: la mattina vado al mercato e il pomeriggio dipingo in soggiorno.', 'U-DEMO-HOST-01', 'D-04'),
    ('R-U-DEMO-HOST-01-D-05', 'Una presenza gentile in casa e qualche pranzo della domenica insieme.', 'U-DEMO-HOST-01', 'D-05'),
    -- Giorgio Testa (Host)
    ('R-U-DEMO-HOST-02-D-01', 'Non fumatore', 'U-DEMO-HOST-02', 'D-01'),
    ('R-U-DEMO-HOST-02-D-02', 'Nessuna preferenza sugli orari', 'U-DEMO-HOST-02', 'D-02'),
    ('R-U-DEMO-HOST-02-D-03', 'Disponibile a condividere gli spazi comuni', 'U-DEMO-HOST-02', 'D-03'),
    ('R-U-DEMO-HOST-02-D-04', 'Sono un grafico freelance e lavoro da casa; la sera suono la chitarra.', 'U-DEMO-HOST-02', 'D-04'),
    ('R-U-DEMO-HOST-02-D-05', 'Una convivenza rilassata, con spese divise in modo semplice.', 'U-DEMO-HOST-02', 'D-05'),
    -- Laura Marino (Host)
    ('R-U-DEMO-HOST-03-D-01', 'Non fumatrice', 'U-DEMO-HOST-03', 'D-01'),
    ('R-U-DEMO-HOST-03-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00', 'U-DEMO-HOST-03', 'D-02'),
    ('R-U-DEMO-HOST-03-D-03', 'Preferisce un uso limitato degli spazi comuni', 'U-DEMO-HOST-03', 'D-03'),
    ('R-U-DEMO-HOST-03-D-04', 'Lavoro in banca con orario d’ufficio e due sere a settimana vado in palestra.', 'U-DEMO-HOST-03', 'D-04'),
    ('R-U-DEMO-HOST-03-D-05', 'Ordine negli spazi comuni e rispetto della privacy di ciascuno.', 'U-DEMO-HOST-03', 'D-05'),
    -- Franco Greco (Host)
    ('R-U-DEMO-HOST-04-D-01', 'Fumatore solo all’esterno', 'U-DEMO-HOST-04', 'D-01'),
    ('R-U-DEMO-HOST-04-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00', 'U-DEMO-HOST-04', 'D-02'),
    ('R-U-DEMO-HOST-04-D-03', 'Disponibile a condividere gli spazi comuni', 'U-DEMO-HOST-04', 'D-03'),
    ('R-U-DEMO-HOST-04-D-04', 'Sono vedovo e passo le giornate tra l’orto condominiale e la cucina.', 'U-DEMO-HOST-04', 'D-04'),
    ('R-U-DEMO-HOST-04-D-05', 'Un aiuto con le commissioni e qualcuno con cui cenare la sera.', 'U-DEMO-HOST-04', 'D-05'),
    -- Silvia Rinaldi (Host)
    ('R-U-DEMO-HOST-05-D-01', 'Non fumatrice', 'U-DEMO-HOST-05', 'D-01'),
    ('R-U-DEMO-HOST-05-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00', 'U-DEMO-HOST-05', 'D-02'),
    ('R-U-DEMO-HOST-05-D-03', 'Disponibile a condividere gli spazi comuni', 'U-DEMO-HOST-05', 'D-03'),
    ('R-U-DEMO-HOST-05-D-04', 'Lavoro in una libreria e nel fine settimana cucino per gli amici.', 'U-DEMO-HOST-05', 'D-04'),
    ('R-U-DEMO-HOST-05-D-05', 'Una persona socievole con cui condividere la casa e qualche serata.', 'U-DEMO-HOST-05', 'D-05'),
    -- Matteo Colombo (Guest)
    ('R-U-DEMO-GUEST-01-D-01', 'Non fumatore', 'U-DEMO-GUEST-01', 'D-01'),
    ('R-U-DEMO-GUEST-01-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00', 'U-DEMO-GUEST-01', 'D-02'),
    ('R-U-DEMO-GUEST-01-D-03', 'Disponibile a condividere gli spazi comuni', 'U-DEMO-GUEST-01', 'D-03'),
    ('R-U-DEMO-GUEST-01-D-04', 'Studio ingegneria, passo la giornata al politecnico e la sera preparo gli esami.', 'U-DEMO-GUEST-01', 'D-04'),
    ('R-U-DEMO-GUEST-01-D-05', 'Una casa tranquilla e la possibilità di dare una mano quando serve.', 'U-DEMO-GUEST-01', 'D-05'),
    -- Federica Bruno (Guest)
    ('R-U-DEMO-GUEST-02-D-01', 'Non fumatrice', 'U-DEMO-GUEST-02', 'D-01'),
    ('R-U-DEMO-GUEST-02-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00', 'U-DEMO-GUEST-02', 'D-02'),
    ('R-U-DEMO-GUEST-02-D-03', 'Preferisce un uso limitato degli spazi comuni', 'U-DEMO-GUEST-02', 'D-03'),
    ('R-U-DEMO-GUEST-02-D-04', 'Faccio la specializzazione in medicina e ho turni in reparto al mattino.', 'U-DEMO-GUEST-02', 'D-04'),
    ('R-U-DEMO-GUEST-02-D-05', 'Spazi personali tranquilli e una convivenza discreta.', 'U-DEMO-GUEST-02', 'D-05'),
    -- Simone Gallo (Guest)
    ('R-U-DEMO-GUEST-03-D-01', 'Fumatore solo all’esterno', 'U-DEMO-GUEST-03', 'D-01'),
    ('R-U-DEMO-GUEST-03-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00', 'U-DEMO-GUEST-03', 'D-02'),
    ('R-U-DEMO-GUEST-03-D-03', 'Disponibile a condividere gli spazi comuni', 'U-DEMO-GUEST-03', 'D-03'),
    ('R-U-DEMO-GUEST-03-D-04', 'Lavoro come cuoco in un ristorante e rientro tardi la sera.', 'U-DEMO-GUEST-03', 'D-04'),
    ('R-U-DEMO-GUEST-03-D-05', 'Cucinare insieme nei giorni liberi e aiutarsi a vicenda.', 'U-DEMO-GUEST-03', 'D-05'),
    -- Alessia Fontana (Guest)
    ('R-U-DEMO-GUEST-04-D-01', 'Non fumatrice', 'U-DEMO-GUEST-04', 'D-01'),
    ('R-U-DEMO-GUEST-04-D-02', 'Nessuna preferenza sugli orari', 'U-DEMO-GUEST-04', 'D-02'),
    ('R-U-DEMO-GUEST-04-D-03', 'Disponibile a condividere gli spazi comuni', 'U-DEMO-GUEST-04', 'D-03'),
    ('R-U-DEMO-GUEST-04-D-04', 'Studio design e lavoro spesso in casa al computer.', 'U-DEMO-GUEST-04', 'D-04'),
    ('R-U-DEMO-GUEST-04-D-05', 'Una convivenza allegra, con qualche attività in comune.', 'U-DEMO-GUEST-04', 'D-05'),
    -- Irene Sala (Guest)
    ('R-U-DEMO-GUEST-05-D-01', 'Non fumatrice', 'U-DEMO-GUEST-05', 'D-01'),
    ('R-U-DEMO-GUEST-05-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00', 'U-DEMO-GUEST-05', 'D-02'),
    ('R-U-DEMO-GUEST-05-D-03', 'Disponibile a condividere gli spazi comuni', 'U-DEMO-GUEST-05', 'D-03'),
    ('R-U-DEMO-GUEST-05-D-04', 'Sono al primo anno di università e la sera studio in biblioteca.', 'U-DEMO-GUEST-05', 'D-04'),
    ('R-U-DEMO-GUEST-05-D-05', 'Un ambiente accogliente dove sentirmi a casa.', 'U-DEMO-GUEST-05', 'D-05');

-- -----------------------------------------------------------------------------
-- Alloggi (Silvia Rinaldi non ne ha: UC_GA_1)
-- La disponibilità comprende il periodo di proposte e convivenze dell'alloggio
-- (RF_GM_1): AL-2026-0101 dal 01/02/2026 per la convivenza conclusa CV-2026-0101.
-- -----------------------------------------------------------------------------
INSERT INTO alloggio (codice, indirizzo, tipologia, data_inizio_disponibilita, data_fine_disponibilita, stato, host_id, area_geografica_id) VALUES
    ('AL-2027-0101', 'Via Gola 12',          'Stanza singola in appartamento condiviso', '2027-02-01', '2027-08-31', 'DISPONIBILE', 'U-DEMO-HOST-01', 'AG-MI-NAVIGLI'),
    ('AL-2027-0102', 'Via Lombardini 7',     'Stanza singola',                           '2027-02-15', '2027-09-30', 'DISPONIBILE', 'U-DEMO-HOST-02', 'AG-MI-NAVIGLI'),
    ('AL-2026-0101', 'Via Ampère 33',        'Stanza singola con bagno privato',         '2026-02-01', '2027-09-30', 'DISPONIBILE', 'U-DEMO-HOST-03', 'AG-MI-CITTASTUDI'),
    ('AL-2027-0104', 'Via Pastrengo 18',     'Stanza singola',                           '2027-01-01', '2027-12-31', 'DISPONIBILE', 'U-DEMO-HOST-04', 'AG-MI-ISOLA');

-- -----------------------------------------------------------------------------
-- Richieste abitative (Irene Sala non ne ha: UC_GR_1)
-- -----------------------------------------------------------------------------
INSERT INTO richiesta_abitativa (codice, data_inizio_permanenza, data_fine_permanenza, stato, guest_id, area_geografica_id) VALUES
    ('RA-2026-0101', '2026-02-01', '2026-07-31', 'ABBINATA', 'U-DEMO-GUEST-04', 'AG-MI-CITTASTUDI'),
    ('RA-2027-0101', '2027-03-01', '2027-07-31', 'ATTIVA',   'U-DEMO-GUEST-01', 'AG-MI-NAVIGLI'),
    ('RA-2027-0102', '2027-03-01', '2027-06-30', 'ATTIVA',   'U-DEMO-GUEST-02', 'AG-MI-CITTASTUDI'),
    ('RA-2027-0103', '2027-01-15', '2027-06-30', 'ABBINATA', 'U-DEMO-GUEST-03', 'AG-MI-ISOLA'),
    ('RA-2027-0104', '2027-04-01', '2027-09-30', 'ATTIVA',   'U-DEMO-GUEST-04', 'AG-MI-ISOLA');

-- -----------------------------------------------------------------------------
-- Proposte di abbinamento
-- -----------------------------------------------------------------------------
INSERT INTO proposta_abbinamento (codice, stato, esito_host, esito_guest, host_id, richiesta_id, operator_id) VALUES
    ('PA-2026-0101', 'ACCETTATA',          'ACCETTATA', 'ACCETTATA', 'U-DEMO-HOST-03', 'RA-2026-0101', 'U-DEMO-OP-01'),
    ('PA-2027-0101', 'IN_ATTESA_RISPOSTA', 'IN_ATTESA', 'IN_ATTESA', 'U-DEMO-HOST-03', 'RA-2027-0102', 'U-DEMO-OP-01'),
    ('PA-2027-0102', 'ACCETTATA',          'ACCETTATA', 'ACCETTATA', 'U-DEMO-HOST-04', 'RA-2027-0103', 'U-DEMO-OP-01');

-- -----------------------------------------------------------------------------
-- Convivenze
-- -----------------------------------------------------------------------------
INSERT INTO convivenza (codice, data_inizio, data_fine_prevista, stato, proposta_id, host_id, guest_id, alloggio_id) VALUES
    ('CV-2026-0101', '2026-02-01', '2026-07-31', 'CONCLUSA', 'PA-2026-0101', 'U-DEMO-HOST-03', 'U-DEMO-GUEST-04', 'AL-2026-0101'),
    ('CV-2027-0101', '2027-01-15', '2027-06-30', 'ATTIVA',   'PA-2027-0102', 'U-DEMO-HOST-04', 'U-DEMO-GUEST-03', 'AL-2027-0104');
