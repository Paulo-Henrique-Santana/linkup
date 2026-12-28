create table suggested_item (
	id bigint generated always as identity primary key,
	event_id bigint not null references event (id),
	kind varchar(20) not null,
	external_id bigint not null,
	title text not null,
	release_year integer,
	image_url text,
	suggested_by_id bigint not null references app_user (id),
	created_at timestamptz not null default now(),
	unique (event_id, kind, external_id)
);

create table suggested_time (
	id bigint generated always as identity primary key,
	event_id bigint not null references event (id),
	time time not null,
	suggested_by_id bigint not null references app_user (id),
	created_at timestamptz not null default now(),
	unique (event_id, time),
	unique (event_id, suggested_by_id)
);
