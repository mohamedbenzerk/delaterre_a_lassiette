-- =====================================================================
-- De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
-- Propriétaire de ce fichier : DevBDD (BDD-1).
--
-- Crée les 11 tables du jeu (MLD de docs/diagrammes/sources/14_MLD.puml).
-- À exécuter sur nemrod.ens2m.fr, dans la base donnée par l'encadrant,
-- AVANT donnees_base.sql.
--
-- ATTENTION : le script supprime d'abord les tables existantes
-- (toutes les parties et tous les joueurs déjà enregistrés sont effacés).
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. Suppression des anciennes tables
--    Ordre : d'abord les tables qui pointent vers les autres (clés étrangères).
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS ACTION;
DROP TABLE IF EXISTS MAIN;
DROP TABLE IF EXISTS INVENTAIRE;
DROP TABLE IF EXISTS MONSTRE;
DROP TABLE IF EXISTS PION;
DROP TABLE IF EXISTS COMPOSITION;
DROP TABLE IF EXISTS CARTE;
DROP TABLE IF EXISTS INGREDIENT;
DROP TABLE IF EXISTS RECETTE;
DROP TABLE IF EXISTS PARTIE;
DROP TABLE IF EXISTS JOUEUR;

-- ---------------------------------------------------------------------
-- 2. Tables de référence (remplies par donnees_base.sql, ne changent pas)
--    Les identifiants sont fixés à la main (pas d'AUTO_INCREMENT) pour être
--    les mêmes que dans le moteur (ingrédients 1 à 9, recettes 1 à 4).
-- ---------------------------------------------------------------------
CREATE TABLE RECETTE (
    id_recette INT         NOT NULL,
    nom        VARCHAR(40) NOT NULL,
    image      VARCHAR(60),
    CONSTRAINT pk_recette PRIMARY KEY (id_recette)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE INGREDIENT (
    id_ingredient INT                                NOT NULL,
    nom           VARCHAR(30)                        NOT NULL,
    type          ENUM('LEGUME', 'CEREALE', 'VIANDE') NOT NULL,
    image         VARCHAR(60),
    CONSTRAINT pk_ingredient PRIMARY KEY (id_ingredient)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE COMPOSITION (
    id_recette    INT NOT NULL,
    id_ingredient INT NOT NULL,
    CONSTRAINT pk_composition PRIMARY KEY (id_recette, id_ingredient),
    CONSTRAINT fk_composition_recette FOREIGN KEY (id_recette)
        REFERENCES RECETTE (id_recette) ON DELETE CASCADE,
    CONSTRAINT fk_composition_ingredient FOREIGN KEY (id_ingredient)
        REFERENCES INGREDIENT (id_ingredient) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE CARTE (
    id_carte       INT                                      NOT NULL,
    nom            VARCHAR(30)                              NOT NULL,
    famille        ENUM('MOUVEMENT', 'ATTAQUE', 'DEFENSE')  NOT NULL,
    valeur         TINYINT                                  NOT NULL DEFAULT 0,
    description    VARCHAR(120),
    nb_exemplaires TINYINT                                  NOT NULL DEFAULT 1,
    image          VARCHAR(60),
    CONSTRAINT pk_carte PRIMARY KEY (id_carte)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 3. Joueurs et parties
-- ---------------------------------------------------------------------
CREATE TABLE JOUEUR (
    id_joueur    INT         NOT NULL AUTO_INCREMENT,
    pseudo       VARCHAR(30) NOT NULL,
    nb_parties   INT         NOT NULL DEFAULT 0,
    nb_victoires INT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_joueur PRIMARY KEY (id_joueur),
    CONSTRAINT uq_joueur_pseudo UNIQUE (pseudo)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ordre_courant : ordre du joueur dont c'est le tour (1 à 4).
-- Il vaut 0 pendant le tour du monstre (écrit par le moteur) :
-- volontairement AUCUNE contrainte qui interdirait 0.
CREATE TABLE PARTIE (
    id_partie     INT         NOT NULL AUTO_INCREMENT,
    nom           VARCHAR(40) NOT NULL,
    etat          ENUM('ATTENTE', 'CHOIX_RECETTE', 'EN_COURS', 'TERMINEE')
                              NOT NULL DEFAULT 'ATTENTE',
    ordre_courant TINYINT     NOT NULL DEFAULT 1,
    num_tour      INT         NOT NULL DEFAULT 1,
    date_creation DATETIME    NOT NULL,
    CONSTRAINT pk_partie PRIMARY KEY (id_partie)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Un pion = un joueur dans une partie.
-- Couleur selon l'ordre : 1 = BLEU (hôte), 2 = ROUGE, 3 = VERT, 4 = JAUNE.
-- rang = 0 tant que le joueur n'a pas fini son plat.
CREATE TABLE PION (
    id_pion           INT                                NOT NULL AUTO_INCREMENT,
    id_joueur         INT                                NOT NULL,
    id_partie         INT                                NOT NULL,
    id_recette        INT                                NULL,
    couleur           VARCHAR(10)                        NOT NULL,
    ordre             TINYINT                            NOT NULL,
    pret              BOOLEAN                            NOT NULL DEFAULT FALSE,
    zone              ENUM('FERME', 'ROUTE', 'CUISINE')  NOT NULL DEFAULT 'FERME',
    index_case        TINYINT                            NOT NULL DEFAULT 0,
    tours_bloques     TINYINT                            NOT NULL DEFAULT 0,
    protege_carte     BOOLEAN                            NOT NULL DEFAULT FALSE,
    tours_epouvantail TINYINT                            NOT NULL DEFAULT 0,
    cible_appat       BOOLEAN                            NOT NULL DEFAULT FALSE,
    rang              TINYINT                            NOT NULL DEFAULT 0,
    score             INT                                NOT NULL DEFAULT 0,
    CONSTRAINT pk_pion PRIMARY KEY (id_pion),
    -- Deux joueurs qui rejoignent en même temps ne peuvent pas avoir le même ordre.
    CONSTRAINT uq_pion_ordre UNIQUE (id_partie, ordre),
    -- Un joueur a au plus un pion par partie.
    CONSTRAINT uq_pion_joueur UNIQUE (id_partie, id_joueur),
    CONSTRAINT ck_pion_ordre CHECK (ordre BETWEEN 1 AND 4),
    CONSTRAINT fk_pion_joueur FOREIGN KEY (id_joueur)
        REFERENCES JOUEUR (id_joueur) ON DELETE CASCADE,
    CONSTRAINT fk_pion_partie FOREIGN KEY (id_partie)
        REFERENCES PARTIE (id_partie) ON DELETE CASCADE,
    CONSTRAINT fk_pion_recette FOREIGN KEY (id_recette)
        REFERENCES RECETTE (id_recette) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 4. Contenu des pions : ingrédients récoltés et cartes en main
-- ---------------------------------------------------------------------
CREATE TABLE INVENTAIRE (
    id_pion       INT NOT NULL,
    id_ingredient INT NOT NULL,
    CONSTRAINT pk_inventaire PRIMARY KEY (id_pion, id_ingredient),
    CONSTRAINT fk_inventaire_pion FOREIGN KEY (id_pion)
        REFERENCES PION (id_pion) ON DELETE CASCADE,
    CONSTRAINT fk_inventaire_ingredient FOREIGN KEY (id_ingredient)
        REFERENCES INGREDIENT (id_ingredient)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Clé primaire (id_pion, emplacement) et non (id_pion, id_carte) :
-- un joueur peut avoir deux fois la même carte (ex. 2 × « Avance 2 »).
CREATE TABLE MAIN (
    id_pion     INT     NOT NULL,
    emplacement TINYINT NOT NULL,
    id_carte    INT     NOT NULL,
    CONSTRAINT pk_main PRIMARY KEY (id_pion, emplacement),
    CONSTRAINT ck_main_emplacement CHECK (emplacement BETWEEN 1 AND 3),
    CONSTRAINT fk_main_pion FOREIGN KEY (id_pion)
        REFERENCES PION (id_pion) ON DELETE CASCADE,
    CONSTRAINT fk_main_carte FOREIGN KEY (id_carte)
        REFERENCES CARTE (id_carte)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 5. Monstres et journal de la partie
-- ---------------------------------------------------------------------
-- Un monstre de chaque type par partie (Sanglier : Ferme, Tempête : Route,
-- Rat : Cuisine), créés par MonstreSQL.initialiser().
CREATE TABLE MONSTRE (
    id_monstre INT                                   NOT NULL AUTO_INCREMENT,
    id_partie  INT                                   NOT NULL,
    type       ENUM('SANGLIER', 'TEMPETE', 'RAT')    NOT NULL,
    zone       ENUM('FERME', 'ROUTE', 'CUISINE')     NOT NULL DEFAULT 'FERME',
    index_case TINYINT                               NOT NULL DEFAULT 0,
    CONSTRAINT pk_monstre PRIMARY KEY (id_monstre),
    CONSTRAINT uq_monstre_type UNIQUE (id_partie, type),
    CONSTRAINT fk_monstre_partie FOREIGN KEY (id_partie)
        REFERENCES PARTIE (id_partie) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Journal : chaque poste relit les actions plus récentes toutes les 0,5 s.
-- texte en VARCHAR(255) : le moteur envoie des messages jusqu'à 250 caractères.
CREATE TABLE ACTION (
    id_action      INT          NOT NULL AUTO_INCREMENT,
    id_partie      INT          NOT NULL,
    id_pion_auteur INT          NULL,
    id_monstre     INT          NULL,
    id_carte       INT          NULL,
    id_pion_cible  INT          NULL,
    num_tour       INT          NOT NULL,
    type           VARCHAR(20)  NOT NULL,
    texte          VARCHAR(255),
    date_action    DATETIME     NOT NULL,
    CONSTRAINT pk_action PRIMARY KEY (id_action),
    CONSTRAINT fk_action_partie FOREIGN KEY (id_partie)
        REFERENCES PARTIE (id_partie) ON DELETE CASCADE,
    CONSTRAINT fk_action_auteur FOREIGN KEY (id_pion_auteur)
        REFERENCES PION (id_pion) ON DELETE SET NULL,
    CONSTRAINT fk_action_monstre FOREIGN KEY (id_monstre)
        REFERENCES MONSTRE (id_monstre) ON DELETE SET NULL,
    CONSTRAINT fk_action_carte FOREIGN KEY (id_carte)
        REFERENCES CARTE (id_carte) ON DELETE SET NULL,
    CONSTRAINT fk_action_cible FOREIGN KEY (id_pion_cible)
        REFERENCES PION (id_pion) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Rend rapide la requête de ActionSQL.lireDepuis (WHERE id_partie = ? AND id_action > ?).
CREATE INDEX idx_action_lecture ON ACTION (id_partie, id_action);
