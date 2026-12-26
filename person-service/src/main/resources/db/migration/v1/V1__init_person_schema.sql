create table if not exists person.countries (
    id serial primary key ,
    active boolean not null default true,
    created timestamp without time zone not null default (now() at time zone 'utc'),
    updated timestamp without time zone not null default (now() at time zone 'utc'),
    name varchar(123) not null ,
    code varchar(3) not null
);

create table if not exists person.addresses (
    id uuid primary key default uuid_generate_v4(),
    active boolean not null default true,
    created timestamp without time zone default (now() at time zone 'utc'),
    updated timestamp without time zone not null default (now() at time zone 'utc'),
    country_id integer not null references person.countries (id),
    address varchar(128) not null,
    zip_code varchar(32) not null,
    city varchar(64) not null
);

create table if not exists person.users
(
    id uuid primary key default uuid_generate_v4(),
    active boolean not null default true,
    created timestamp without time zone not null default (now() at time zone 'utc'),
    updated timestamp without time zone not null default (now() at time zone 'utc'),
    email varchar(1024) not null ,
    first_name varchar(64) not null ,
    last_name varchar(64) not null ,
    address_id UUID not null references person.addresses (id)
);

create table if not exists person.individuals (
    id uuid primary key default uuid_generate_v4(),
    active boolean not null default true,
    created timestamp without time zone not null default (now() at time zone 'utc'),
    updated timestamp without time zone not null default (now() at time zone 'utc'),
    phone_number varchar(64) not null ,
    passport_number varchar(64) not null ,
    user_id uuid not null references person.users (id)
);



