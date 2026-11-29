-- =====================================================================
-- De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
-- Propriétaire de ce fichier : DevBDD (BDD-1).
--
-- Remplit les tables de référence : 9 ingrédients, 4 recettes,
-- 16 lignes de composition et 10 sortes de cartes (36 cartes en tout).
-- À exécuter APRÈS creation_base.sql.
--
-- Les noms doivent rester exactement ceux-ci : le moteur reconnaît les
-- ingrédients et les cartes d'après leur nom (Ingredient.versCode, Carte.creer).
-- Les identifiants des ingrédients (1 à 9) sont dans le même ordre que dans
-- moteur.Plateau, ceux des recettes (1 à 4) dans le même ordre que moteur.Jeu.
-- =====================================================================

SET NAMES utf8mb4;

-- On vide d'abord les tables (dans l'ordre des clés étrangères) :
-- le script peut ainsi être relancé sans erreur de doublon.
-- (Si des parties ont déjà des ingrédients en inventaire, relancer
-- creation_base.sql avant, sinon la base refuse de vider INGREDIENT.)
DELETE FROM COMPOSITION;
DELETE FROM RECETTE;
DELETE FROM INGREDIENT;
DELETE FROM CARTE;

-- ---------------------------------------------------------------------
-- Ingrédients (image = icône du dossier src/resources/icones/)
-- ---------------------------------------------------------------------
INSERT INTO INGREDIENT (id_ingredient, nom, type, image) VALUES
    (1, 'Carotte',        'LEGUME',  'carotte.png'),
    (2, 'Pomme de terre', 'LEGUME',  'pomme_de_terre.png'),
    (3, 'Tomate',         'LEGUME',  'tomate.png'),
    (4, 'Oignon',         'LEGUME',  'oignon.png'),
    (5, 'Courgette',      'LEGUME',  'courgette.png'),
    (6, 'Blé',            'CEREALE', 'ble.png'),
    (7, 'Bœuf',           'VIANDE',  'boeuf.png'),
    (8, 'Poulet',         'VIANDE',  'poulet.png'),
    (9, 'Agneau',         'VIANDE',  'agneau.png');

-- ---------------------------------------------------------------------
-- Recettes (image = fiche du dossier src/resources/recettes/)
-- ---------------------------------------------------------------------
INSERT INTO RECETTE (id_recette, nom, image) VALUES
    (1, 'Tajine',             'recette_tajine.png'),
    (2, 'Couscous',           'recette_couscous.png'),
    (3, 'Burger',             'recette_burger.png'),
    (4, 'Poulet aux légumes', 'recette_poulet_legumes.png');

-- ---------------------------------------------------------------------
-- Composition : les 4 ingrédients de chaque recette
-- ---------------------------------------------------------------------
INSERT INTO COMPOSITION (id_recette, id_ingredient) VALUES
    -- Tajine : Agneau, Carotte, Pomme de terre, Oignon
    (1, 9), (1, 1), (1, 2), (1, 4),
    -- Couscous : Poulet, Blé, Courgette, Carotte
    (2, 8), (2, 6), (2, 5), (2, 1),
    -- Burger : Bœuf, Blé, Tomate, Oignon
    (3, 7), (3, 6), (3, 3), (3, 4),
    -- Poulet aux légumes : Poulet, Pomme de terre, Courgette, Tomate
    (4, 8), (4, 2), (4, 5), (4, 3);

-- ---------------------------------------------------------------------
-- Cartes (même contenu que src/resources/cartes/liste_cartes.txt)
-- ---------------------------------------------------------------------
INSERT INTO CARTE (id_carte, nom, famille, valeur, description, nb_exemplaires, image) VALUES
    (1,  'Avance 1',    'MOUVEMENT', 1, 'Avance de 1 case.',                              6, 'carte_avance1.png'),
    (2,  'Avance 2',    'MOUVEMENT', 2, 'Avance de 2 cases.',                             6, 'carte_avance2.png'),
    (3,  'Avance 3',    'MOUVEMENT', 3, 'Avance de 3 cases.',                             5, 'carte_avance3.png'),
    (4,  'Avance 4',    'MOUVEMENT', 4, 'Avance de 4 cases.',                             4, 'carte_avance4.png'),
    (5,  'Sécheresse',  'ATTAQUE',   0, 'La cible recule de 2 cases.',                    3, 'carte_secheresse.png'),
    (6,  'Panne',       'ATTAQUE',   0, 'La cible passe son prochain tour.',              3, 'carte_panne.png'),
    (7,  'Vol',         'ATTAQUE',   0, 'La cible perd 1 ingrédient (Ferme).',            2, 'carte_vol.png'),
    (8,  'Appât',       'ATTAQUE',   0, 'Le monstre ira chez la cible.',                  2, 'carte_appat.png'),
    (9,  'Bouclier',    'DEFENSE',   0, 'Annule la prochaine attaque.',                   3, 'carte_bouclier.png'),
    (10, 'Épouvantail', 'DEFENSE',   0, 'Le monstre ne t''attaque pas pendant 2 tours.',  2, 'carte_epouvantail.png');

-- ---------------------------------------------------------------------
-- Vérifications (résultats attendus en commentaire)
-- ---------------------------------------------------------------------
SELECT COUNT(*) AS nb_ingredients FROM INGREDIENT;            -- 9
SELECT COUNT(*) AS nb_recettes FROM RECETTE;                  -- 4
SELECT COUNT(*) AS nb_compositions FROM COMPOSITION;          -- 16
SELECT SUM(nb_exemplaires) AS nb_cartes FROM CARTE;           -- 36
SELECT r.nom AS recette, GROUP_CONCAT(i.nom ORDER BY i.id_ingredient SEPARATOR ', ') AS ingredients
FROM RECETTE r
JOIN COMPOSITION c ON c.id_recette = r.id_recette
JOIN INGREDIENT i ON i.id_ingredient = c.id_ingredient
GROUP BY r.id_recette, r.nom
ORDER BY r.id_recette;
