-- Normalize unit_of_measure values to match UnitOfMeasure enum names
UPDATE products SET unit_of_measure = 'PIECE'     WHERE unit_of_measure IN ('Piece', 'piece', 'PCS', 'pcs', 'PIECES', 'pieces');
UPDATE products SET unit_of_measure = 'KILOGRAM'  WHERE unit_of_measure IN ('kg', 'KG', 'Kg', 'Kilogram', 'kilogram', 'KILOGRAMS');
UPDATE products SET unit_of_measure = 'GRAM'      WHERE unit_of_measure IN ('g', 'G', 'Gram', 'gram', 'GRAMS');
UPDATE products SET unit_of_measure = 'LITER'     WHERE unit_of_measure IN ('Liter', 'liter', 'L', 'l', 'Litre', 'litre', 'LITERS', 'LITRES');
UPDATE products SET unit_of_measure = 'MILLILITER' WHERE unit_of_measure IN ('ml', 'ML', 'Ml', 'Milliliter', 'milliliter', 'MILLILITERS');
UPDATE products SET unit_of_measure = 'BOTTLE'    WHERE unit_of_measure IN ('Bottle', 'bottle', 'BOTTLES');
UPDATE products SET unit_of_measure = 'CAN'       WHERE unit_of_measure IN ('Can', 'can', 'CANS');
UPDATE products SET unit_of_measure = 'BOX'       WHERE unit_of_measure IN ('Box', 'box', 'BOXES');
UPDATE products SET unit_of_measure = 'BAG'       WHERE unit_of_measure IN ('Bag', 'bag', 'BAGS');
UPDATE products SET unit_of_measure = 'PACK'      WHERE unit_of_measure IN ('Pack', 'pack', 'PACKS');
UPDATE products SET unit_of_measure = 'JAR'       WHERE unit_of_measure IN ('Jar', 'jar', 'JARS');
UPDATE products SET unit_of_measure = 'CARTON'    WHERE unit_of_measure IN ('Carton', 'carton', 'CARTONS');
UPDATE products SET unit_of_measure = 'TIN'       WHERE unit_of_measure IN ('Tin', 'tin', 'TINS');
UPDATE products SET unit_of_measure = 'TUBE'      WHERE unit_of_measure IN ('Tube', 'tube', 'TUBES');
UPDATE products SET unit_of_measure = 'TUB'       WHERE unit_of_measure IN ('Tub', 'tub', 'TUBS');
UPDATE products SET unit_of_measure = 'BLOCK'     WHERE unit_of_measure IN ('Block', 'block', 'BLOCKS');
UPDATE products SET unit_of_measure = 'BUNCH'     WHERE unit_of_measure IN ('Bunch', 'bunch', 'BUNCHES');
UPDATE products SET unit_of_measure = 'ROLL'      WHERE unit_of_measure IN ('Roll', 'roll', 'ROLLS');
UPDATE products SET unit_of_measure = 'DOZEN'     WHERE unit_of_measure IN ('Dozen', 'dozen', 'DOZENS');
UPDATE products SET unit_of_measure = 'DECK'      WHERE unit_of_measure IN ('Deck', 'deck', 'DECKS');
UPDATE products SET unit_of_measure = 'CARD'      WHERE unit_of_measure IN ('Card', 'card', 'CARDS');

ALTER TABLE products
    ADD CONSTRAINT chk_unit_of_measure CHECK (unit_of_measure IN (
        'PIECE', 'KILOGRAM', 'GRAM', 'LITER', 'MILLILITER',
        'BOTTLE', 'CAN', 'BOX', 'BAG', 'PACK',
        'JAR', 'CARTON', 'TIN', 'TUBE', 'TUB',
        'BLOCK', 'BUNCH', 'ROLL', 'DOZEN', 'DECK', 'CARD'
    ));
