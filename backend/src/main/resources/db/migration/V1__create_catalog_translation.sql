create table catalog_translation (
	source_hash varchar(64) primary key,
	translated_text text not null,
	created_at timestamptz not null default now()
);
