insert into care_groups (name, age_band) values
    ('Солнышко', '3-5 лет'), ('Ромашки', '5-7 лет');

insert into dishes (name, slot, portion_g, energy_kcal) values
    ('Каша овсяная', 'BREAKFAST', 160, 148),
    ('Омлет запечённый', 'BREAKFAST', 150, 125),
    ('Суп овощной', 'LUNCH_SOUP', 200, 86),
    ('Суп с вермишелью', 'LUNCH_SOUP', 200, 92),
    ('Тефтели с гречкой', 'LUNCH_MAIN', 190, 224),
    ('Курица с рисом', 'LUNCH_MAIN', 190, 218),
    ('Запеканка творожная', 'SNACK', 150, 105),
    ('Йогурт и яблоко', 'SNACK', 140, 118);

insert into menu_days (menu_date, group_id, portions) values
    ('2026-12-14', 1, 18), ('2026-12-14', 2, 20);

insert into menu_entries (menu_id, slot, dish_id) values
    (1, 'BREAKFAST', 1), (1, 'LUNCH_SOUP', 3), (1, 'LUNCH_MAIN', 5), (1, 'SNACK', 7),
    (2, 'BREAKFAST', 2), (2, 'LUNCH_SOUP', 4), (2, 'LUNCH_MAIN', 6), (2, 'SNACK', 8);
