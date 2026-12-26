create schema if not exists person;

create schema if not exists person_history;

create extension if not exists "uuid-ossp";

set search_path to person,person_history,public;

