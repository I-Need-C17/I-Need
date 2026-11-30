-- =============================================================================
-- I-Need - Dataset di TEST - Dati comuni a tutte le suite
-- Fonte: TCS v1.0.1 §2.5 «Dati di test» (dataset comune) e Test Plan §6.5.
-- Eseguire dopo 00_reset.sql e prima dello script della suite (suite/TC_*.sql).
--
-- Elementi che dipendono dalla suite e NON sono in questo file:
--   - AL-2027-0001 (alloggio di Emanuele Russo): assente in TC_GA_1;
--   - RA-2027-0001 (richiesta di Marco Rossi): assente in TC_GR_1;
--   - PA-2027-0006 (Emanuele Russo - Marco Rossi): solo in TC_GM_2.
--
-- Solo dati fittizi. Password di tutti gli account di test: Test.Ineed2027
-- (hash BCrypt, compatibile con il BCryptPasswordEncoder di SecurityConfig).
-- =============================================================================

-- -----------------------------------------------------------------------------
-- Aree geografiche (TCS §2.5 «Aree geografiche»)
-- -----------------------------------------------------------------------------
INSERT INTO area_geografica (id_area, citta, zona) VALUES
    ('AG-MI-NAVIGLI',     'Milano', 'Navigli'),
    ('AG-MI-ISOLA',       'Milano', 'Isola'),
    ('AG-MI-CITTASTUDI',  'Milano', 'Città Studi');

-- -----------------------------------------------------------------------------
-- Utenti (TCS §2.5 «Utenti»; idUtente come nella fixture della TCS).
-- Gli scenari del RAD indicano per alcuni utenti il solo nome: il cognome resta
-- vuoto, così il nominativo mostrato coincide con quello degli oracoli.
-- -----------------------------------------------------------------------------
INSERT INTO utente_registrato (id_utente, nome, cognome, email, password, data_nascita, ruolo) VALUES
    -- Guest
    ('U-GUEST-01', 'Marco',       'Rossi',   'marco.rossi@test.ineed.example',    '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '2003-04-12', 'GUEST'),
    ('U-GUEST-02', 'Luca',        '',        'luca@test.ineed.example',           '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '2004-09-03', 'GUEST'),
    ('U-GUEST-03', 'Sara',        '',        'sara@test.ineed.example',           '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '2002-01-27', 'GUEST'),
    ('U-GUEST-04', 'Andrea',      'Neri',    'andrea.neri@test.ineed.example',    '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '2001-06-18', 'GUEST'),
    ('U-GUEST-05', 'Davide',      'Moretti', 'davide.moretti@test.ineed.example', '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '1998-11-05', 'GUEST'),
    ('U-GUEST-06', 'Elena',       'Conti',   'elena.conti@test.ineed.example',    '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '2004-02-14', 'GUEST'),
    -- Host
    ('U-HOST-01',  'Emanuele',    'Russo',   'emanuele.russo@test.ineed.example', '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '1979-03-22', 'HOST'),
    ('U-HOST-02',  'Giulia',      'Bianchi', 'giulia.bianchi@test.ineed.example', '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '1985-07-09', 'HOST'),
    ('U-HOST-03',  'Marta',       'Verdi',   'marta.verdi@test.ineed.example',    '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '1954-10-30', 'HOST'),
    ('U-HOST-04',  'Chiara',      'Galli',   'chiara.galli@test.ineed.example',   '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '1988-12-01', 'HOST'),
    ('U-HOST-05',  'Paolo',       'Ferri',   'paolo.ferri@test.ineed.example',    '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '1982-05-16', 'HOST'),
    -- Operator
    ('U-OP-01',    'Luigi',       '',        'luigi@test.ineed.example',          '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '1990-08-21', 'OPERATOR'),
    ('U-OP-02',    'Jean Claude', '',        'jean.claude@test.ineed.example',    '$2a$10$OoKG07si0Sokl37RLCCuBuOia4W816BuP.Qnibmy0p9kqgTH5dTFa', '1987-04-02', 'OPERATOR');

-- -----------------------------------------------------------------------------
-- Questionario delle preferenze QP-01 e domande D-01 ... D-05 (TCS §2.5).
-- opzioni (JSONB): le risposte ammesse delle domande chiuse, con la forma
-- maschile e femminile come voci distinte; array vuoto per le domande a testo
-- libero.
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
-- Risposte: una per ciascuna delle cinque domande, per gli undici Host e Guest
-- (TCS §2.5, tabelle «Risposte alle domande chiuse» e «a testo libero»).
-- idRisposta = R-<idUtente>-<idDomanda>.
-- -----------------------------------------------------------------------------
INSERT INTO risposta (id_risposta, valore, convivente_id, domanda_id) VALUES
    -- Emanuele Russo (Host)
    ('R-U-HOST-01-D-01', 'Non fumatore', 'U-HOST-01', 'D-01'),
    ('R-U-HOST-01-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00', 'U-HOST-01', 'D-02'),
    ('R-U-HOST-01-D-03', 'Disponibile a condividere gli spazi comuni', 'U-HOST-01', 'D-03'),
    ('R-U-HOST-01-D-04', 'Lavoro da casa nei giorni feriali e cucino spesso la sera; nel weekend faccio lunghe passeggiate.', 'U-HOST-01', 'D-04'),
    ('R-U-HOST-01-D-05', 'Una persona tranquilla e ordinata con cui condividere qualche cena e due chiacchiere.', 'U-HOST-01', 'D-05'),
    -- Giulia Bianchi (Host) - risposte chiuse dello scenario SC_GM_3
    ('R-U-HOST-02-D-01', 'Non fumatrice', 'U-HOST-02', 'D-01'),
    ('R-U-HOST-02-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00', 'U-HOST-02', 'D-02'),
    ('R-U-HOST-02-D-03', 'Disponibile a condividere gli spazi comuni', 'U-HOST-02', 'D-03'),
    ('R-U-HOST-02-D-04', 'Esco presto la mattina per lavoro e rientro nel tardo pomeriggio; la sera leggo o guardo un film.', 'U-HOST-02', 'D-04'),
    ('R-U-HOST-02-D-05', 'Compagnia e aiuto reciproco nelle piccole faccende, nel rispetto degli spazi di ciascuno.', 'U-HOST-02', 'D-05'),
    -- Marta Verdi (Host)
    ('R-U-HOST-03-D-01', 'Non fumatrice', 'U-HOST-03', 'D-01'),
    ('R-U-HOST-03-D-02', 'Nessuna preferenza sugli orari', 'U-HOST-03', 'D-02'),
    ('R-U-HOST-03-D-03', 'Disponibile a condividere gli spazi comuni', 'U-HOST-03', 'D-03'),
    ('R-U-HOST-03-D-04', 'Sono in pensione, curo le piante del balcone e passo molto tempo in casa.', 'U-HOST-03', 'D-04'),
    ('R-U-HOST-03-D-05', 'Qualcuno con cui scambiare due parole e che mi dia una mano con la spesa.', 'U-HOST-03', 'D-05'),
    -- Chiara Galli (Host)
    ('R-U-HOST-04-D-01', 'Fumatrice solo all’esterno', 'U-HOST-04', 'D-01'),
    ('R-U-HOST-04-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00', 'U-HOST-04', 'D-02'),
    ('R-U-HOST-04-D-03', 'Preferisce un uso limitato degli spazi comuni', 'U-HOST-04', 'D-03'),
    ('R-U-HOST-04-D-04', 'Lavoro su turni in ospedale, anche di notte, e di giorno spesso riposo.', 'U-HOST-04', 'D-04'),
    ('R-U-HOST-04-D-05', 'Una convivenza indipendente, con orari flessibili e poche interferenze.', 'U-HOST-04', 'D-05'),
    -- Paolo Ferri (Host)
    ('R-U-HOST-05-D-01', 'Non fumatore', 'U-HOST-05', 'D-01'),
    ('R-U-HOST-05-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00', 'U-HOST-05', 'D-02'),
    ('R-U-HOST-05-D-03', 'Disponibile a condividere gli spazi comuni', 'U-HOST-05', 'D-03'),
    ('R-U-HOST-05-D-04', 'Lavoro in ufficio tutto il giorno; la sera rientro tardi e mi piace cucinare.', 'U-HOST-05', 'D-04'),
    ('R-U-HOST-05-D-05', 'Una persona affidabile che condivida le spese e rispetti la casa.', 'U-HOST-05', 'D-05'),
    -- Marco Rossi (Guest)
    ('R-U-GUEST-01-D-01', 'Non fumatore', 'U-GUEST-01', 'D-01'),
    ('R-U-GUEST-01-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00', 'U-GUEST-01', 'D-02'),
    ('R-U-GUEST-01-D-03', 'Disponibile a condividere gli spazi comuni', 'U-GUEST-01', 'D-03'),
    ('R-U-GUEST-01-D-04', 'Studio all’università, seguo le lezioni al mattino e il pomeriggio studio in casa; la sera vado a dormire presto.', 'U-GUEST-01', 'D-04'),
    ('R-U-GUEST-01-D-05', 'Un ambiente tranquillo per studiare e qualcuno con cui condividere qualche cena.', 'U-GUEST-01', 'D-05'),
    -- Luca (Guest)
    ('R-U-GUEST-02-D-01', 'Non fumatore', 'U-GUEST-02', 'D-01'),
    ('R-U-GUEST-02-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00', 'U-GUEST-02', 'D-02'),
    ('R-U-GUEST-02-D-03', 'Disponibile a condividere gli spazi comuni', 'U-GUEST-02', 'D-03'),
    ('R-U-GUEST-02-D-04', 'Frequento le lezioni tutto il giorno e la sera studio in camera.', 'U-GUEST-02', 'D-04'),
    ('R-U-GUEST-02-D-05', 'Una casa silenziosa e una convivenza rispettosa.', 'U-GUEST-02', 'D-05'),
    -- Sara (Guest)
    ('R-U-GUEST-03-D-01', 'Fumatrice solo all’esterno', 'U-GUEST-03', 'D-01'),
    ('R-U-GUEST-03-D-02', 'Nessuna preferenza sugli orari', 'U-GUEST-03', 'D-02'),
    ('R-U-GUEST-03-D-03', 'Disponibile a condividere gli spazi comuni', 'U-GUEST-03', 'D-03'),
    ('R-U-GUEST-03-D-04', 'Faccio uno stage in centro e la sera esco spesso con amici.', 'U-GUEST-03', 'D-04'),
    ('R-U-GUEST-03-D-05', 'Una convivenza informale e aperta, senza troppe regole.', 'U-GUEST-03', 'D-05'),
    -- Andrea Neri (Guest)
    ('R-U-GUEST-04-D-01', 'Non fumatore', 'U-GUEST-04', 'D-01'),
    ('R-U-GUEST-04-D-02', 'Nessuna preferenza sugli orari', 'U-GUEST-04', 'D-02'),
    ('R-U-GUEST-04-D-03', 'Disponibile a condividere gli spazi comuni', 'U-GUEST-04', 'D-03'),
    ('R-U-GUEST-04-D-04', 'Lavoro part-time come barista e studio il pomeriggio.', 'U-GUEST-04', 'D-04'),
    ('R-U-GUEST-04-D-05', 'Condividere la quotidianità e aiutare in casa quando serve.', 'U-GUEST-04', 'D-05'),
    -- Davide Moretti (Guest)
    ('R-U-GUEST-05-D-01', 'Fumatore solo all’esterno', 'U-GUEST-05', 'D-01'),
    ('R-U-GUEST-05-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00', 'U-GUEST-05', 'D-02'),
    ('R-U-GUEST-05-D-03', 'Preferisce un uso limitato degli spazi comuni', 'U-GUEST-05', 'D-03'),
    ('R-U-GUEST-05-D-04', 'Sono un dottorando, lavoro fino a tardi in laboratorio e rientro la sera.', 'U-GUEST-05', 'D-04'),
    ('R-U-GUEST-05-D-05', 'Indipendenza e rispetto degli orari di ciascuno.', 'U-GUEST-05', 'D-05'),
    -- Elena Conti (Guest)
    ('R-U-GUEST-06-D-01', 'Non fumatrice', 'U-GUEST-06', 'D-01'),
    ('R-U-GUEST-06-D-02', 'Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00', 'U-GUEST-06', 'D-02'),
    ('R-U-GUEST-06-D-03', 'Preferisce un uso limitato degli spazi comuni', 'U-GUEST-06', 'D-03'),
    ('R-U-GUEST-06-D-04', 'Studio infermieristica, ho tirocini al mattino presto e la sera sono a casa.', 'U-GUEST-06', 'D-04'),
    ('R-U-GUEST-06-D-05', 'Un ambiente tranquillo, con spazi personali ben separati.', 'U-GUEST-06', 'D-05');

-- -----------------------------------------------------------------------------
-- Alloggi (TCS §2.5 «Alloggi»). AL-2027-0001 di Emanuele Russo è negli script
-- di suite. Nessun alloggio nella zona Isola (scelta HI1 di TC_GM_1).
-- La disponibilità di ogni alloggio comprende il periodo delle proposte e delle
-- convivenze che lo riguardano (RF_GM_1): AL-2026-0001 dal 01/03/2026 per
-- CV-2026-0001, AL-2027-0004 dal 01/02/2027 per PA-2027-0002.
-- -----------------------------------------------------------------------------
INSERT INTO alloggio (codice, indirizzo, tipologia, data_inizio_disponibilita, data_fine_disponibilita, stato, host_id, area_geografica_id) VALUES
    ('AL-2026-0001', 'Via Giovanni Pacini 14',      'Stanza singola in appartamento condiviso', '2026-03-01', '2027-06-30', 'DISPONIBILE', 'U-HOST-02', 'AG-MI-CITTASTUDI'),
    ('AL-2027-0003', 'Via Vigevano 8',              'Stanza singola',                           '2027-02-01', '2027-07-31', 'DISPONIBILE', 'U-HOST-03', 'AG-MI-NAVIGLI'),
    ('AL-2027-0004', 'Via Pascoli 21',              'Stanza singola',                           '2027-02-01', '2027-08-31', 'DISPONIBILE', 'U-HOST-04', 'AG-MI-CITTASTUDI'),
    ('AL-2027-0005', 'Alzaia Naviglio Grande 40',   'Stanza singola',                           '2027-01-15', '2027-07-31', 'DISPONIBILE', 'U-HOST-05', 'AG-MI-NAVIGLI');

-- -----------------------------------------------------------------------------
-- Richieste abitative (TCS §2.5 «Richieste abitative»).
-- RA-2027-0001 di Marco Rossi è negli script di suite (assente in TC_GR_1).
-- RA-2026-0001 (Sara, ABBINATA): richiesta storica da cui è nata la convivenza
-- CONCLUSA CV-2026-0001.
-- -----------------------------------------------------------------------------
INSERT INTO richiesta_abitativa (codice, data_inizio_permanenza, data_fine_permanenza, stato, guest_id, area_geografica_id) VALUES
    ('RA-2026-0001', '2026-03-01', '2026-08-31', 'ABBINATA', 'U-GUEST-03', 'AG-MI-CITTASTUDI'),
    ('RA-2027-0003', '2027-03-01', '2027-08-31', 'ATTIVA',   'U-GUEST-03', 'AG-MI-ISOLA'),
    ('RA-2027-0004', '2027-02-01', '2027-06-30', 'ATTIVA',   'U-GUEST-02', 'AG-MI-CITTASTUDI'),
    ('RA-2027-0006', '2027-03-01', '2027-06-30', 'ATTIVA',   'U-GUEST-06', 'AG-MI-CITTASTUDI'),
    ('RA-2027-0010', '2027-02-01', '2027-07-31', 'ABBINATA', 'U-GUEST-04', 'AG-MI-NAVIGLI'),
    ('RA-2027-0011', '2027-03-01', '2027-08-31', 'ABBINATA', 'U-GUEST-05', 'AG-MI-CITTASTUDI');

-- -----------------------------------------------------------------------------
-- Proposte di abbinamento (TCS §2.5 «Proposte di abbinamento»).
-- PA-2027-0006 è solo nello script della suite TC_GM_2.
-- PA-2026-0001, PA-2027-0001 e PA-2027-0003: proposte accettate da cui sono
-- nate CV-2026-0001, CV-2027-0001 e CV-2027-0002 (associazione «genera»,
-- proposta_id obbligatorio e univoco).
-- -----------------------------------------------------------------------------
INSERT INTO proposta_abbinamento (codice, stato, esito_host, esito_guest, host_id, richiesta_id, operator_id) VALUES
    ('PA-2026-0001', 'ACCETTATA',          'ACCETTATA', 'ACCETTATA', 'U-HOST-02', 'RA-2026-0001', 'U-OP-01'),
    ('PA-2027-0001', 'ACCETTATA',          'ACCETTATA', 'ACCETTATA', 'U-HOST-03', 'RA-2027-0010', 'U-OP-01'),
    ('PA-2027-0002', 'RIFIUTATA',          'RIFIUTATA', 'IN_ATTESA', 'U-HOST-04', 'RA-2027-0004', 'U-OP-02'),
    ('PA-2027-0003', 'ACCETTATA',          'ACCETTATA', 'ACCETTATA', 'U-HOST-04', 'RA-2027-0011', 'U-OP-02'),
    ('PA-2027-0005', 'IN_ATTESA_RISPOSTA', 'ACCETTATA', 'IN_ATTESA', 'U-HOST-02', 'RA-2027-0004', 'U-OP-01');

-- -----------------------------------------------------------------------------
-- Convivenze (TCS §2.5 «Convivenze»).
-- CV-2026-0001 CONCLUSA (2026) per i frame FS3, fuori da febbraio 2027 (SC_GC_2).
-- -----------------------------------------------------------------------------
INSERT INTO convivenza (codice, data_inizio, data_fine_prevista, stato, proposta_id, host_id, guest_id, alloggio_id) VALUES
    ('CV-2027-0001', '2027-02-01', '2027-07-31', 'ATTIVA',   'PA-2027-0001', 'U-HOST-03', 'U-GUEST-04', 'AL-2027-0003'),
    ('CV-2027-0002', '2027-03-01', '2027-08-31', 'ATTIVA',   'PA-2027-0003', 'U-HOST-04', 'U-GUEST-05', 'AL-2027-0004'),
    ('CV-2026-0001', '2026-03-01', '2026-08-31', 'CONCLUSA', 'PA-2026-0001', 'U-HOST-02', 'U-GUEST-03', 'AL-2026-0001');
