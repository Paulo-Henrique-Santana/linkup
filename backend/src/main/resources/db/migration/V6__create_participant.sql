alter table event add column invite_code uuid not null default gen_random_uuid() unique;
alter table event alter column invite_code drop default;

create table participant (
	id bigint generated always as identity primary key,
	event_id bigint not null references event (id),
	user_id bigint not null references app_user (id),
	created_at timestamptz not null default now(),
	unique (event_id, user_id)
);

insert into participant (event_id, user_id, created_at)
select id, creator_id, created_at from event;
