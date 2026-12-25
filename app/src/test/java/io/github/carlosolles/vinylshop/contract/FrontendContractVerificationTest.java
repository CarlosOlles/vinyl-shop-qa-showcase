package io.github.carlosolles.vinylshop.contract;

import static io.github.carlosolles.vinylshop.support.TestDataBuilders.aRecord;
import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import io.github.carlosolles.vinylshop.domain.DiscountCode;
import io.github.carlosolles.vinylshop.domain.Format;
import io.github.carlosolles.vinylshop.repository.CartRepository;
import io.github.carlosolles.vinylshop.repository.DiscountCodeRepository;
import io.github.carlosolles.vinylshop.repository.RecordRepository;
import io.github.carlosolles.vinylshop.service.CartService;
import io.github.carlosolles.vinylshop.support.PostgresTestcontainer;
import io.github.carlosolles.vinylshop.support.TestDataBuilders.RecordBuilder;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Replays every interaction of the frontend's Pact contract
 * ({@code frontend/pacts/}, written by the consumer tests of Task 28) against the
 * running application, one test per interaction.
 *
 * <p><b>Layer:</b> contract, provider side (full Spring context on a real port, real
 * PostgreSQL in Testcontainers).
 *
 * <p><b>Risk covered:</b> the API changes something the frontend relies on: a renamed
 * or removed field, another type or price format, another status code or error format.
 * The unit tests of both sides would stay green, because each side tests its own
 * idea of the API.
 *
 * <p><b>Why this layer:</b> it needs the real responses but no browser, and it only
 * looks at what the frontend uses; {@code openApiCheck} watches the whole published
 * API (ADR 0004, {@code docs/adr/0004-pact-in-addition-to-openapi-checks.md}).
 *
 * <p><b>Real vs mocked:</b> nothing is mocked; the frontend is represented by its
 * committed contract. Requests go over HTTP to a random port, so filters, JSON and
 * error handling are the ones the frontend meets.
 *
 * <p><b>Provider states:</b> each {@code @State} method creates the data one
 * precondition of the contract asks for, and returns the generated ids, which Pact
 * puts into the request. An interaction whose state has no method here fails. The
 * states create their own rows even where the seed would do, so the contract does
 * not depend on which rows the seed has.
 *
 * <p>Tagged {@code contract}: {@code :app:test} excludes it, {@code :app:contractTest}
 * runs only it (D11).
 * https://github.com/pact-foundation/pact-jvm/blob/4_7_7/provider/junit5/README.md
 */
@Tag("contract")
@Provider("vinyl-shop-api")
@PactFolder("../frontend/pacts") // Gradle runs tests in the module directory (app/).
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(PostgresTestcontainer.class)
class FrontendContractVerificationTest {

    /** The page size the API uses when the request has none, as in the contract. */
    private static final int DEFAULT_PAGE_SIZE = 20;

    @LocalServerPort
    private int port;

    @Autowired
    private RecordRepository records;

    @Autowired
    private CartRepository carts;

    @Autowired
    private DiscountCodeRepository discountCodes;

    @Autowired
    private CartService cartService;

    private final List<Long> createdRecords = new ArrayList<>();

    private final List<DiscountCode> createdCodes = new ArrayList<>();

    @BeforeEach
    void sendRequestsToTheRunningApplication(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("localhost", port));
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void theApiKeepsTheContract(PactVerificationContext context) {
        context.verifyInteraction();
    }

    @AfterEach
    void deleteWhatTheInteractionCommitted() {
        // Carts first: a record or a code that is in a cart cannot be deleted. All of them,
        // because the "create a cart" request makes one whose id is not known here;
        // the seed has no carts.
        carts.deleteAll();
        records.deleteAllById(createdRecords);
        discountCodes.deleteAll(createdCodes);
    }

    @State("the catalogue has records")
    void theCatalogueHasRecords() {
        save(aRecord());
    }

    @State("the catalogue has more than one page of records")
    void theCatalogueHasMoreThanOnePageOfRecords() {
        for (int i = 0; i <= DEFAULT_PAGE_SIZE; i++) {
            save(aRecord().withTitle("Title " + i));
        }
    }

    @State("a Jazz LP from 1959 on the label Columbia exists")
    void aJazzLpFrom1959OnTheLabelColumbiaExists() {
        save(aRecord().withStyle("Jazz").withFormat(Format.LP).withYear(1959).withLabel("Columbia"));
    }

    @State("a record by Miles Davis exists")
    void aRecordByMilesDavisExists() {
        save(aRecord().withArtist("Miles Davis"));
    }

    // The ids are returned as a Long, not as text: the add-to-cart request puts
    // recordId in its JSON body, and the API rejects a number sent as a string.

    @State("a record exists")
    Map<String, Object> aRecordExists() {
        return Map.of("recordId", save(aRecord()));
    }

    @State("a record with stock 0 exists")
    Map<String, Object> aRecordWithStock0Exists() {
        return Map.of("recordId", save(aRecord().withStock(0)));
    }

    @State("an empty cart exists")
    Map<String, Object> anEmptyCartExists() {
        return Map.of("cartId", cartService.createCart().getId());
    }

    /** Exactly one record: the contract expects an empty cart after removing it. */
    @State("a cart with one record in it exists")
    Map<String, Object> aCartWithOneRecordInItExists() {
        UUID cartId = cartService.createCart().getId();
        long recordId = save(aRecord());
        cartService.addItem(cartId, recordId, 1);
        return Map.of("cartId", cartId, "recordId", recordId);
    }

    /** The contract asks for a fourth copy, which the stock must refuse. */
    @State("a cart with 1 copy of a record with stock 3 exists")
    Map<String, Object> aCartWith1CopyOfARecordWithStock3Exists() {
        UUID cartId = cartService.createCart().getId();
        long recordId = save(aRecord().withStock(3));
        cartService.addItem(cartId, recordId, 1);
        return Map.of("cartId", cartId, "recordId", recordId);
    }

    @State("the discount code PACT10 exists")
    void theDiscountCodePact10Exists() {
        saveCode("PACT10", LocalDate.of(2999, 12, 31));
    }

    @State("the discount code PACTOLD has expired")
    void theDiscountCodePactoldHasExpired() {
        saveCode("PACTOLD", LocalDate.of(2020, 1, 1));
    }

    @State("a cart with one record and a discount code exists")
    Map<String, Object> aCartWithOneRecordAndADiscountCodeExists() {
        UUID cartId = cartService.createCart().getId();
        cartService.addItem(cartId, save(aRecord()), 1);
        saveCode("PACT10", LocalDate.of(2999, 12, 31));
        cartService.applyDiscountCode(cartId, "PACT10");
        return Map.of("cartId", cartId);
    }

    // Nothing to create for the three states below. They check the precondition, so a
    // seed that ever used one of these ids is reported as such and not as a wrong 200.

    @State("no record has the id 999999999")
    void noRecordHasTheId999999999() {
        assertThat(records.existsById(999_999_999L)).isFalse();
    }

    @State("no cart has the id 00000000-0000-4000-8000-000000000000")
    void noCartHasTheFixedId() {
        assertThat(carts.existsById(UUID.fromString("00000000-0000-4000-8000-000000000000"))).isFalse();
    }

    @State("no discount code is called PACTNONE")
    void noDiscountCodeIsCalledPactnone() {
        assertThat(discountCodes.findByCode("PACTNONE")).isEmpty();
    }

    private void saveCode(String code, LocalDate lastDay) {
        createdCodes.add(discountCodes.save(DiscountCode.ofPercentage(code, 10, lastDay)));
    }

    private long save(RecordBuilder record) {
        long id = records.save(record.build()).getId();
        createdRecords.add(id);
        return id;
    }
}
