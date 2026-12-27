create table event (
	id bigint generated always as identity primary key,
	date date not null,
	status varchar(20) not null,
	creator_id bigint not null references app_user (id),
	created_at timestamptz not null default now()
);
