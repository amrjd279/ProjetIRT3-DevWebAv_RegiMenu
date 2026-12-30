import assert from 'node:assert/strict';
import test from 'node:test';
import { countTotalWithoutAccount, formatUsageDate, summarizeUsage, summarizeUserUsage } from './adminUsage.js';

test('keeps the daily count, the visitors share and the running total separate', () => {
  assert.deepEqual(
    summarizeUsage({
      date: '2026-12-23',
      timeZone: 'UTC',
      requestCountToday: 7,
      withoutAccountToday: 3,
      requestCountTotal: 128,
    }),
    { today: 7, withoutAccountToday: 3, total: 128, dayLabel: '23/12/2026 UTC' },
  );
});

test('shows zero before the usage is loaded', () => {
  assert.deepEqual(
    summarizeUsage(null),
    { today: 0, withoutAccountToday: 0, total: 0, dayLabel: '' },
  );
});

test('reads both counters of a user', () => {
  assert.deepEqual(summarizeUserUsage({ requestCount: 42, requestCountToday: 4 }), { today: 4, total: 42 });
});

test('keeps the running total of a user who made no call today', () => {
  assert.deepEqual(summarizeUserUsage({ requestCount: 42, requestCountToday: 0 }), { today: 0, total: 42 });
});

test('formats the UTC day without shifting it to the local time zone', () => {
  assert.equal(formatUsageDate('2026-01-01'), '01/01/2026');
  assert.equal(formatUsageDate(undefined), '');
});

test('counts the calls without account so that the table adds up to the global total', () => {
  const users = [{ requestCount: 62 }, { requestCount: 52 }];

  assert.equal(countTotalWithoutAccount({ requestCountTotal: 125 }, users), 11);
  assert.equal(countTotalWithoutAccount({ requestCountTotal: 100 }, users), 0);
});
