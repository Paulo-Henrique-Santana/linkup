alter table app_user add column provider varchar(20) not null default 'discord';
alter table app_user alter column provider drop default;
alter table app_user rename column discord_id to provider_user_id;
alter table app_user alter column provider_user_id type varchar(255);
alter table app_user drop constraint app_user_discord_id_key;
alter table app_user add unique (provider, provider_user_id);
