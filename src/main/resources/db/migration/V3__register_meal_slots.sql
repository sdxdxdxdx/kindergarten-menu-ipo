create table meal_slots (
    code varchar(20) primary key check (code in ('BREAKFAST', 'LUNCH_SOUP', 'LUNCH_MAIN', 'SNACK')),
    label varchar(40) not null,
    meal_name varchar(24) not null,
    display_order integer not null unique check (display_order > 0)
);

insert into meal_slots (code, label, meal_name, display_order) values
    ('BREAKFAST', 'Завтрак', 'Завтрак', 1),
    ('LUNCH_SOUP', 'Обед: первое', 'Обед', 2),
    ('LUNCH_MAIN', 'Обед: второе', 'Обед', 3),
    ('SNACK', 'Полдник', 'Полдник', 4);

alter table dishes
    add constraint fk_dish_meal_slot foreign key (slot) references meal_slots (code);

alter table menu_entries
    add constraint fk_entry_meal_slot foreign key (slot) references meal_slots (code);
