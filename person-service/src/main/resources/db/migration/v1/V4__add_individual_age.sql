alter table person.individuals
    add column if not exists age integer;

alter table person_history.individuals_history
    add column if not exists age integer;

do $$
begin
    if not exists (
        select 1
        from pg_constraint
        where conname = 'chk_individuals_age'
          and conrelid = 'person.individuals'::regclass
    ) then
        alter table person.individuals
            add constraint chk_individuals_age check (age is null or (age >= 0 and age <= 150));
    end if;
end
$$;
