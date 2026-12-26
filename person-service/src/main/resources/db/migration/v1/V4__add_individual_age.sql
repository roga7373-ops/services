alter table person.individuals
    add column if not exists age integer;

alter table person.individuals
    drop constraint if exists chk_individuals_age;

alter table person.individuals
    add constraint chk_individuals_age check (age is null or (age >= 0 and age <= 150));

alter table person_history.individuals_history
    add column if not exists age integer;
