/**
 * Consumer contract tests for the catalogue functions of the API client.
 *
 * - Pyramid layer: contract, consumer side (Pact JS + Vitest, `npm run test:pact`).
 * - Risk covered: the API stops returning what the catalogue and the detail page
 *   use (a renamed field, a price as a number or with one decimal, another error
 *   format) while the tests of each side stay green on their own.
 * - Why this layer: unit tests stub the response, so they cannot notice that the
 *   real one changed; an E2E test would, but later and without naming the field.
 * - Real / mocked: the client functions and HTTP are real; the API is the Pact
 *   mock server. The contract written to `pacts/` is replayed against the real
 *   API by the provider verification (Task 29).
 */
import { MatchersV3 } from '@pact-foundation/pact';
import { describe, expect, it } from 'vitest';
import {
  acceptJson,
  fetchFrom,
  injectedPath,
  money,
  pact,
  problemBody,
  problemHeaders,
} from './pact-setup';
import {
  getFacets,
  getRecord,
  listRecords,
  type Facets,
  type Page,
  type RecordSummary,
} from './records';

const { eachLike, integer, regex, string } = MatchersV3;

const FORMAT = '^(LP|EP|SINGLE)$';

const record: RecordSummary = {
  id: 42,
  artist: 'Miles Davis',
  title: 'Kind of Blue',
  year: 1959,
  label: 'Columbia',
  style: 'Jazz',
  format: 'LP',
  price: '19.90',
  stock: 3,
};

// `satisfies` makes a field added to the client's type fail to compile here
// until the contract covers it.
const recordLike = {
  id: integer(record.id),
  artist: string(record.artist),
  title: string(record.title),
  year: integer(record.year),
  label: string(record.label),
  style: string(record.style),
  format: regex(FORMAT, record.format),
  price: money(record.price),
  stock: integer(record.stock),
} satisfies Record<keyof RecordSummary, unknown>;

/** A page of records, and the matchers for it: at least one record, any totals. */
function pageOfRecords(page: number, totalElements: number, totalPages: number) {
  const example: Page<RecordSummary> = {
    content: [record],
    page,
    size: 20,
    totalElements,
    totalPages,
  };
  const like = {
    content: eachLike(recordLike),
    page: integer(page),
    size: integer(example.size),
    totalElements: integer(totalElements),
    totalPages: integer(totalPages),
  } satisfies Record<keyof Page<RecordSummary>, unknown>;
  return { example, like };
}

describe('listRecords', () => {
  it('gets a page of the catalogue', async () => {
    const { example, like } = pageOfRecords(1, 21, 2);

    await pact
      .addInteraction()
      .given('the catalogue has more than one page of records')
      .uponReceiving('a request for the second page of the catalogue')
      .withRequest('GET', '/api/records', (request) => {
        request.query({ page: '1' }).headers(acceptJson);
      })
      .willRespondWith(200, (response) => {
        response.jsonBody(like);
      })
      .executeTest(async ({ url }) => {
        expect(await listRecords({ page: 1 }, fetchFrom(url))).toEqual(example);
      });
  });

  it('gets the records that match every filter', async () => {
    const { example, like } = pageOfRecords(0, 1, 1);

    await pact
      .addInteraction()
      .given('a Jazz LP from 1959 on the label Columbia exists')
      .uponReceiving('a request for the catalogue with every filter')
      .withRequest('GET', '/api/records', (request) => {
        request
          .query({
            page: '0',
            yearFrom: '1950',
            yearTo: '1960',
            label: 'Columbia',
            style: 'Jazz',
            format: 'LP',
          })
          .headers(acceptJson);
      })
      .willRespondWith(200, (response) => {
        response.jsonBody(like);
      })
      .executeTest(async ({ url }) => {
        const filters = {
          yearFrom: 1950,
          yearTo: 1960,
          label: 'Columbia',
          style: 'Jazz',
          format: 'LP',
        } as const;
        expect(await listRecords({ page: 0, ...filters }, fetchFrom(url))).toEqual(example);
      });
  });

  it('gets the records that match a search', async () => {
    const { example, like } = pageOfRecords(0, 1, 1);

    await pact
      .addInteraction()
      .given('a record by Miles Davis exists')
      .uponReceiving('a search for "davis"')
      .withRequest('GET', '/api/records', (request) => {
        request.query({ page: '0', q: 'davis' }).headers(acceptJson);
      })
      .willRespondWith(200, (response) => {
        response.jsonBody(like);
      })
      .executeTest(async ({ url }) => {
        expect(await listRecords({ page: 0, q: 'davis' }, fetchFrom(url))).toEqual(example);
      });
  });

  // One order is enough here: the API answers an unknown one with 400, and the names of all
  // of them are compared with the OpenAPI contract in components/filters.dom.test.ts.
  it('gets the catalogue in the order asked for', async () => {
    const { example, like } = pageOfRecords(0, 21, 2);

    await pact
      .addInteraction()
      .given('the catalogue has records')
      .uponReceiving('a request for the catalogue from the lowest price to the highest')
      .withRequest('GET', '/api/records', (request) => {
        request.query({ page: '0', sort: 'PRICE_ASC' }).headers(acceptJson);
      })
      .willRespondWith(200, (response) => {
        response.jsonBody(like);
      })
      .executeTest(async ({ url }) => {
        expect(await listRecords({ page: 0, sort: 'PRICE_ASC' }, fetchFrom(url))).toEqual(example);
      });
  });

  // No provider state: the filters are wrong whatever the catalogue holds.
  it('gets an explanation when the filters are invalid', async () => {
    const detail = 'yearFrom (1990) must not be greater than yearTo (1980).';

    await pact
      .addInteraction()
      .uponReceiving('a request for the catalogue with an inverted year range')
      .withRequest('GET', '/api/records', (request) => {
        request.query({ page: '0', yearFrom: '1990', yearTo: '1980' }).headers(acceptJson);
      })
      .willRespondWith(400, (response) => {
        response.headers(problemHeaders).jsonBody(problemBody('Bad Request', detail));
      })
      .executeTest(async ({ url }) => {
        await expect(
          listRecords({ page: 0, yearFrom: 1990, yearTo: 1980 }, fetchFrom(url)),
        ).rejects.toMatchObject({ name: 'ApiError', status: 400, title: 'Bad Request', detail });
      });
  });
});

describe('getFacets', () => {
  it('gets the values the filters can take', async () => {
    const facets: Facets = {
      labels: ['Columbia'],
      styles: ['Jazz'],
      formats: ['LP'],
      minYear: 1954,
      maxYear: 2018,
    };
    const facetsLike = {
      labels: eachLike(string('Columbia')),
      styles: eachLike(string('Jazz')),
      formats: eachLike(regex(FORMAT, 'LP')),
      minYear: integer(1954),
      maxYear: integer(2018),
    } satisfies Record<keyof Facets, unknown>;

    await pact
      .addInteraction()
      .given('the catalogue has records')
      .uponReceiving('a request for the filter values')
      .withRequest('GET', '/api/records/facets', (request) => {
        request.headers(acceptJson);
      })
      .willRespondWith(200, (response) => {
        response.jsonBody(facetsLike);
      })
      .executeTest(async ({ url }) => {
        expect(await getFacets(fetchFrom(url))).toEqual(facets);
      });
  });
});

describe('getRecord', () => {
  it('gets a record', async () => {
    await pact
      .addInteraction()
      .given('a record exists')
      .uponReceiving('a request for a record')
      .withRequest(
        'GET',
        injectedPath('/api/records/${recordId}', '/api/records/42'),
        (request) => {
          request.headers(acceptJson);
        },
      )
      .willRespondWith(200, (response) => {
        response.jsonBody(recordLike);
      })
      .executeTest(async ({ url }) => {
        expect(await getRecord(42, fetchFrom(url))).toEqual(record);
      });
  });

  // Edge case: the page shows "sold out" for exactly 0, so here the value itself
  // is the contract. A sold-out record must not be a 404 or have a null stock.
  it('gets a sold-out record with stock 0', async () => {
    await pact
      .addInteraction()
      .given('a record with stock 0 exists')
      .uponReceiving('a request for a sold-out record')
      .withRequest(
        'GET',
        injectedPath('/api/records/${recordId}', '/api/records/42'),
        (request) => {
          request.headers(acceptJson);
        },
      )
      .willRespondWith(200, (response) => {
        response.jsonBody({ ...recordLike, stock: 0 });
      })
      .executeTest(async ({ url }) => {
        expect(await getRecord(42, fetchFrom(url))).toEqual({ ...record, stock: 0 });
      });
  });

  it('gets an explanation when the record does not exist', async () => {
    const detail = 'Record 999999999 was not found.';

    await pact
      .addInteraction()
      .given('no record has the id 999999999')
      .uponReceiving('a request for a record that does not exist')
      .withRequest('GET', '/api/records/999999999', (request) => {
        request.headers(acceptJson);
      })
      .willRespondWith(404, (response) => {
        response.headers(problemHeaders).jsonBody(problemBody('Not Found', detail));
      })
      .executeTest(async ({ url }) => {
        await expect(getRecord(999999999, fetchFrom(url))).rejects.toMatchObject({
          name: 'ApiError',
          status: 404,
          title: 'Not Found',
          detail,
        });
      });
  });
});
