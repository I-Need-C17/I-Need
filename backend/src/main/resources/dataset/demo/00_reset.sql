-- =============================================================================
-- I-Need - Dataset DIMOSTRATIVO - Reset
-- Svuota tutte le tabelle delle entity (CD_InterfacciamentoDatiPersistenti).
-- Primo script del caricamento dimostrativo: CANCELLA tutti i dati presenti.
-- Lo schema non viene modificato: è generato da Hibernate a partire dalle entity.
-- Le tabelle sono elencate in un'unica TRUNCATE, così l'ordine delle chiavi
-- esterne non conta e non serve CASCADE.
-- =============================================================================
TRUNCATE TABLE
    convivenza,
    proposta_abbinamento,
    richiesta_abitativa,
    alloggio,
    risposta,
    domanda,
    questionario_preferenze,
    utente_registrato,
    area_geografica;
