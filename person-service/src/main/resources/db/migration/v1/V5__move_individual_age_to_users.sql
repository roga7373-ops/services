alter table person.users
    add column if not exists age integer;

update person.users u
set age = i.age
from person.individuals i
where i.user_id = u.id
  and i.age is not null
  and u.age is null;

alter table person_history.users_history
    add column if not exists age integer;

do $$
begin
    if not exists (
        select 1
        from pg_constraint
        where conname = 'chk_users_age'
          and conrelid = 'person.users'::regclass
    ) then
        alter table person.users
            add constraint chk_users_age check (age is null or (age >= 0 and age <= 150));
    end if;
end
$$;

alter table person.individuals
    drop constraint if exists chk_individuals_age;

alter table person.individuals
    drop column if exists age;

alter table person_history.individuals_history
    drop column if exists age;
