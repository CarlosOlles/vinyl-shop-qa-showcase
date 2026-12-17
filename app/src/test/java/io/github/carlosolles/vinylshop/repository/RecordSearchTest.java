package io.github.carlosolles.vinylshop.repository;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.carlosolles.vinylshop.domain.Record;
import io.github.carlosolles.vinylshop.domain.RecordFilter;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

/**
 * The free-text search of {@link RecordRepository} against the seed catalogue
 * (issue #11): artist and title, case and accents ignored, extra spaces,
 * characters that must match literally ({@code /}, {@code '}, {@code %},
 * {@code _}, {@code \}), no results, empty and blank terms, and the search
 * combined with filters and pagination.
 *
 * <p><b>Layer:</b> integration slice ({@code @DataJpaTest}: JPA, Flyway and the
 * repositories only, no web layer), on a real PostgreSQL.
 *
 * <p><b>Risk covered:</b> {@code unaccent} or {@code lower} applied to only one
 * side of the comparison (the column or the term: plan, section 6, the v2 bug
 * {@code camaron} no longer finding {@code Camarón}), a search over one of the two
 * columns only, a {@code %} or {@code _} acting as a wildcard, a quote breaking
 * the query, a blank term that searches for nothing instead of returning the
 * whole catalogue (D9), and a search that ignores, or is joined with OR to, the
 * filters and pagination.
 *
 * <p><b>Why this layer:</b> {@code unaccent} is a PostgreSQL extension
 * ({@code V1__baseline.sql}) that no in-memory database has, and what
 * {@code LIKE ... ESCAPE} matches is decided by the engine; only the real
 * database proves it (ADR 0001). The string rules alone (trim, collapse, escape)
 * are unit tested in {@code SearchTermNormaliserTest}.
 *
 * <p><b>Real vs mocked:</b> nothing is mocked. The terms go through
 * {@link RecordFilter}, as from the controller, so the normalisation is part of
 * the path. Expected records come from the whole catalogue through a Java oracle
 * that folds case and accents with {@link Normalizer}, independently of the SQL.
 * Rows a test adds are rolled back with the test (cleanup rule in
 * {@code TestDataBuilders}).
 */
@DataJpaTest
// Keep the container's datasource: by default the slice would look for an
// embedded database instead, and there is none (ADR 0001).
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class RecordSearchTest {

    private static final Pageable ALL_BY_ID = PageRequest.of(0, 1000, Sort.by("id"));

    @Autowired
    private RecordRepository repository;

    private List<Record> catalogue;

    @BeforeEach
    void loadCatalogue() {
        catalogue = repository.findAll(Sort.by("id"));
    }

    @Test
    void searchMatchesTheTitle() {
        // Issue #11, "Search matches artist and title": a word only in one title.
        assertThat(search("sidewinder")).extracting(Record::getTitle).containsExactly("The Sidewinder");
    }

    @Test
    void searchMatchesTheArtist() {
        // ... and a word only in one record's artist ("Nevermind" has no "nirvana").
        assertThat(search("nirvana")).extracting(Record::getTitle).containsExactly("Nevermind");
    }

    @Test
    void searchMatchesInsideAWordNotOnlyAtTheStart() {
        // "Contains": a fragment from the middle of the artist finds the record.
        assertThat(search("lebrij")).extracting(Record::getTitle).containsExactly("Persecución");
    }

    @Test
    void searchMatchesEitherColumn() {
        // "Miles Davis" is the artist of four records and part of one title: the
        // columns are joined with OR, so each record comes back once.
        assertThat(search("miles davis")).extracting(Record::getTitle)
                .containsExactly("Kind of Blue", "Bags' Groove", "Miles Davis Volume 1", "Bitches Brew");
    }

    @ParameterizedTest(name = "''{0}'' finds {1}")
    @CsvSource(delimiter = '|', value = {
        // Issue #11, "Search ignores case and accents".
        "camaron  | Camarón de la Isla",
        "CAMARÓN  | Camarón de la Isla",
        "Camarón  | Camarón de la Isla",
        "CAMARON  | Camarón de la Isla",
        "pena     | Juan Peña \"El Lebrijano\"",
        "PEÑA     | Juan Peña \"El Lebrijano\"",
        "lucia    | Paco de Lucía",
        "rosalia  | Rosalía",
        // An accent on the term where the data has none: unaccent on the term too.
        "nírvána  | Nirvana"
    })
    void artistSearchIgnoresCaseAndAccents(String term, String artist) {
        List<Record> found = search(term);

        assertThat(found).isNotEmpty().extracting(Record::getArtist).containsOnly(artist);
        assertThat(found).isEqualTo(expected(term));
    }

    @ParameterizedTest(name = "''{0}'' finds the title ''{1}''")
    @CsvSource(delimiter = '|', value = {
        // Accents on the title side, not only on the artist.
        "koln concert | The Köln Concert",
        "TRAICION     | Senderos de traición",
        "persecucion  | Persecución"
    })
    void titleSearchIgnoresCaseAndAccents(String term, String title) {
        assertThat(search(term)).extracting(Record::getTitle).containsExactly(title);
    }

    @ParameterizedTest(name = "''{0}''")
    @ValueSource(strings = {"   camaron de la isla   ", "camaron   de  la    isla", "\tcamaron de la isla\n"})
    void extraSpacesFindTheSameRecordsAsSingleSpaces(String term) {
        // Issue #11, "Search ignores extra spaces".
        List<Record> singleSpaced = search("camaron de la isla");

        assertThat(singleSpaced).hasSize(2);
        assertThat(search(term)).isEqualTo(singleSpaced);
    }

    @Test
    void slashMatchesLiterally() {
        // Issue #11, "Special characters are matched literally": AC/DC.
        assertThat(search("AC/DC")).hasSize(3).extracting(Record::getArtist).containsOnly("AC/DC");
        assertThat(search("ac/dc")).isEqualTo(search("AC/DC"));
    }

    @Test
    void apostropheMatchesLiterallyAndDoesNotBreakTheQuery() {
        // A lone quote: bound as a parameter, so it is data, not SQL.
        List<Record> found = search("'");

        assertThat(found).extracting(Record::getTitle)
                .contains("Bags' Groove", "What's Going On", "100% Colombian", "Appetite for Destruction");
        assertThat(found).isEqualTo(expected("'")).hasSizeLessThan(catalogue.size());
        assertThat(search("guns n' roses")).extracting(Record::getTitle).containsExactly("Appetite for Destruction");
    }

    @Test
    void percentMatchesLiterally() {
        // Unescaped, "%" would be a wildcard and match every record.
        assertThat(search("%")).extracting(Record::getTitle).containsExactly("100% Colombian");
        assertThat(search("100%")).extracting(Record::getTitle).containsExactly("100% Colombian");
    }

    @Test
    void underscoreMatchesLiterally() {
        // Unescaped, "_" would match any one character: every record. No seed row
        // has one, so a row of the test's own is the only possible match.
        Record own = repository.saveAndFlush(aRecord().withTitle("Snake_case Blues").build());

        assertThat(search("_")).containsExactly(own);
        assertThat(search("e_c")).containsExactly(own);
    }

    @Test
    void backslashMatchesLiterally() {
        // The pattern's escape character: unescaped, "\" would turn the closing "%"
        // into a literal percent sign and match only values ending in "%".
        Record own = repository.saveAndFlush(aRecord().withTitle("Back\\slash").build());

        assertThat(search("\\")).containsExactly(own);
        assertThat(search("k\\s")).containsExactly(own);
    }

    @Test
    void noMatchIsAnEmptyPageWithZeroTotals() {
        // Issue #11, "No results": not an error.
        RecordFilter nothing = new RecordFilter("zzz no such record", null, null, null, null, null);

        Page<Record> page = repository.findMatching(nothing, PageRequest.of(0, 20, Sort.by("id")));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getTotalPages()).isZero();
    }

    @ParameterizedTest(name = "''{0}'' is the whole catalogue")
    @ValueSource(strings = {"", " ", "   ", "\t\n"})
    void emptyOrBlankTermIsTheWholeCatalogue(String term) {
        // D9 and issue #11, "Empty or blank search returns the whole catalogue".
        assertThat(search(term)).isEqualTo(catalogue);
    }

    @Test
    void blankTermStillAppliesTheFilters() {
        // D9: "any active filters still apply".
        RecordFilter blankAndJazz = new RecordFilter("   ", null, null, null, "Jazz", null);

        assertThat(repository.findMatching(blankAndJazz, ALL_BY_ID).getContent())
                .isEqualTo(catalogue.stream().filter(r -> r.getStyle().equals("Jazz")).toList());
    }

    @Test
    void searchCombinesWithFiltersAndPagination() {
        // Issue #11, "Search combined with filters and pagination". "miles davis"
        // alone matches 4 records (1956, 1957, 1959, 1970); from 1957 on, 3 remain,
        // over two pages of 2. OR between search and filter would return all 4 and
        // more.
        RecordFilter filter = new RecordFilter("miles davis", 1957, null, null, null, null);

        Page<Record> first = repository.findMatching(filter, PageRequest.of(0, 2, Sort.by("id")));
        Page<Record> second = repository.findMatching(filter, PageRequest.of(1, 2, Sort.by("id")));

        assertThat(first.getTotalElements()).isEqualTo(3);
        assertThat(first.getTotalPages()).isEqualTo(2);
        assertThat(first.getContent()).extracting(Record::getTitle).containsExactly("Kind of Blue", "Bags' Groove");
        assertThat(second.getContent()).extracting(Record::getTitle).containsExactly("Bitches Brew");
        assertThat(repository.countMatching(filter)).isEqualTo(3);
    }

    private List<Record> search(String term) {
        return repository.findMatching(new RecordFilter(term, null, null, null, null, null), ALL_BY_ID).getContent();
    }

    /** The oracle: records whose folded artist or title contains the folded term. */
    private List<Record> expected(String term) {
        String folded = fold(term.strip());
        return catalogue.stream()
                .filter(r -> fold(r.getArtist()).contains(folded) || fold(r.getTitle()).contains(folded))
                .toList();
    }

    /** Lower case without accents: decompose, then drop the combining marks. */
    private static String fold(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
