package com.linkup.catalog.igdb;

import static java.util.Map.entry;

import com.linkup.catalog.CatalogGameDetails;
import com.linkup.catalog.CatalogLanguageSupport;
import com.linkup.catalog.CatalogStore;
import com.linkup.catalog.CatalogStoreLink;
import com.linkup.catalog.igdb.IgdbGameDetails.Label;
import com.linkup.catalog.igdb.IgdbGameDetails.LanguageSupport;
import com.linkup.catalog.igdb.IgdbGameDetails.MultiplayerMode;
import com.linkup.catalog.igdb.IgdbGameDetails.Video;
import com.linkup.catalog.igdb.IgdbGameDetails.Website;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.util.StringUtils;

final class IgdbDetailsMapper {

	private static final String IMAGE_URL = "https://images.igdb.com/igdb/image/upload/t_cover_small_2x/%s.jpg";

	private static final String TRAILER_BASE_URL = "https://www.youtube.com/watch?v=";

	private static final int MAX_PLAUSIBLE_PLAYERS = 1000;

	private static final Comparator<Video> BEST_TRAILER = Comparator.comparing(IgdbDetailsMapper::trailerRank)
		.thenComparing(Video::id);

	private static final Map<Long, String> GENRES = Map.ofEntries(entry(2L, "Apontar e clicar"), entry(4L, "Luta"),
			entry(5L, "Tiro"), entry(7L, "Música"), entry(8L, "Plataforma"), entry(9L, "Quebra-cabeça"),
			entry(10L, "Corrida"), entry(11L, "Estratégia em tempo real"), entry(12L, "RPG"), entry(13L, "Simulação"),
			entry(14L, "Esporte"), entry(15L, "Estratégia"), entry(16L, "Estratégia por turnos"), entry(24L, "Tático"),
			entry(25L, "Hack and slash e briga de rua"), entry(26L, "Perguntas e respostas"), entry(30L, "Pinball"),
			entry(31L, "Aventura"), entry(32L, "Indie"), entry(33L, "Arcade"), entry(34L, "Romance visual"),
			entry(35L, "Cartas e tabuleiro"), entry(36L, "MOBA"));

	private static final Map<Long, String> THEMES = Map.ofEntries(entry(1L, "Ação"), entry(17L, "Fantasia"),
			entry(18L, "Ficção científica"), entry(19L, "Terror"), entry(20L, "Suspense"), entry(21L, "Sobrevivência"),
			entry(22L, "Histórico"), entry(23L, "Furtividade"), entry(27L, "Comédia"), entry(28L, "Negócios"),
			entry(31L, "Drama"), entry(32L, "Não ficção"), entry(33L, "Sandbox"), entry(34L, "Educativo"),
			entry(35L, "Infantil"), entry(38L, "Mundo aberto"), entry(39L, "Guerra"), entry(40L, "Festa"),
			entry(41L, "4X"), entry(42L, "Erótico"), entry(43L, "Mistério"), entry(44L, "Romance"));

	private static final Map<Long, String> GAME_MODES = Map.of(1L, "Um jogador", 2L, "Multijogador", 3L, "Cooperativo",
			4L, "Tela dividida", 5L, "MMO", 6L, "Battle royale");

	private IgdbDetailsMapper() {
	}

	static CatalogGameDetails toDetails(IgdbGameDetails game) {
		boolean rated = game.totalRating() != null && game.totalRatingCount() != null && game.totalRatingCount() > 0;
		return new CatalogGameDetails(game.name(), releaseYear(game.firstReleaseDate()), imageUrl(game.cover()),
				game.summary(), rated ? game.totalRating() / 10 : null, rated ? game.totalRatingCount() : 0,
				translate(game.genres(), GENRES), translate(game.themes(), THEMES),
				translate(game.gameModes(), GAME_MODES), maxOnlinePlayers(game.multiplayerModes()),
				portugueseSupport(game.languageSupports()), trailerUrl(game.videos()), storeLinks(game.websites()));
	}

	static Integer releaseYear(Instant firstReleaseDate) {
		return firstReleaseDate == null ? null : firstReleaseDate.atZone(ZoneOffset.UTC).getYear();
	}

	static String imageUrl(IgdbGame.Cover cover) {
		return cover == null ? null : IMAGE_URL.formatted(cover.imageId());
	}

	private static List<String> translate(List<Label> labels, Map<Long, String> translations) {
		return stream(labels).map((label) -> translations.getOrDefault(label.id(), label.name())).toList();
	}

	private static Integer maxOnlinePlayers(List<MultiplayerMode> modes) {
		return stream(modes).flatMap((mode) -> Stream.of(mode.onlinemax(), mode.onlinecoopmax()))
			.filter((players) -> players != null && players > 1 && players <= MAX_PLAUSIBLE_PLAYERS)
			.max(Comparator.naturalOrder())
			.orElse(null);
	}

	private static List<CatalogLanguageSupport> portugueseSupport(List<LanguageSupport> supports) {
		return stream(supports)
			.filter((support) -> support.language() != null && "pt-BR".equals(support.language().locale()))
			.map((support) -> languageSupport(support.languageSupportType()))
			.filter(Objects::nonNull)
			.distinct()
			.sorted()
			.toList();
	}

	private static CatalogLanguageSupport languageSupport(Integer type) {
		return switch (type) {
			case 1 -> CatalogLanguageSupport.AUDIO;
			case 2 -> CatalogLanguageSupport.SUBTITLES;
			case 3 -> CatalogLanguageSupport.INTERFACE;
			case null, default -> null;
		};
	}

	private static String trailerUrl(List<Video> videos) {
		return stream(videos).filter((video) -> StringUtils.hasText(video.videoId()) && nameOf(video).contains("trailer"))
			.min(BEST_TRAILER)
			.map((video) -> TRAILER_BASE_URL + video.videoId())
			.orElse(null);
	}

	private static int trailerRank(Video video) {
		return switch (nameOf(video)) {
			case "launch trailer" -> 0;
			case "trailer" -> 1;
			case "gameplay trailer" -> 2;
			default -> 3;
		};
	}

	private static String nameOf(Video video) {
		return video.name() == null ? "" : video.name().toLowerCase(Locale.ROOT);
	}

	private static List<CatalogStoreLink> storeLinks(List<Website> websites) {
		Map<CatalogStore, String> urls = new EnumMap<>(CatalogStore.class);
		stream(websites).filter((website) -> StringUtils.hasText(website.url())).forEach((website) -> {
			CatalogStore store = store(website.type());
			if (store != null) {
				urls.putIfAbsent(store, website.url());
			}
		});
		if (urls.containsKey(CatalogStore.STEAM)) {
			urls.keySet().retainAll(List.of(CatalogStore.STEAM));
		}
		else if (urls.size() > 1) {
			urls.remove(CatalogStore.OFFICIAL_SITE);
		}
		return urls.entrySet().stream().map((link) -> new CatalogStoreLink(link.getKey(), link.getValue())).toList();
	}

	private static CatalogStore store(Integer websiteType) {
		return switch (websiteType) {
			case 1 -> CatalogStore.OFFICIAL_SITE;
			case 10, 11 -> CatalogStore.APP_STORE;
			case 12 -> CatalogStore.GOOGLE_PLAY;
			case 13 -> CatalogStore.STEAM;
			case 15 -> CatalogStore.ITCH_IO;
			case 16 -> CatalogStore.EPIC_GAMES;
			case 17 -> CatalogStore.GOG;
			case 22 -> CatalogStore.XBOX;
			case 23 -> CatalogStore.PLAYSTATION;
			case 24 -> CatalogStore.NINTENDO;
			case 25 -> CatalogStore.META;
			case 26 -> CatalogStore.GAME_JOLT;
			case null, default -> null;
		};
	}

	private static <T> Stream<T> stream(List<T> values) {
		return values == null ? Stream.empty() : values.stream();
	}

}
