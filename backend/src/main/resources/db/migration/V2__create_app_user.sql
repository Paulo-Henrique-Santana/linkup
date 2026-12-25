create table app_user (
	id bigint generated always as identity primary key,
	discord_id varchar(20) not null unique,
	name text not null,
	avatar_url text,
	created_at timestamptz not null default now()
);
