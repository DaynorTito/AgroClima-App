import test from 'node:test';
import assert from 'node:assert/strict';
import { errorHandler } from '../src/middlewares/errorHandler.js';

test('database failures log the safe driver code without logging SQL', () => {
  const logger = test.mock.method(console, 'error');
  let statusCode;
  const response = {
    status(code) {
      statusCode = code;
      return this;
    },
    json() {},
  };

  errorHandler(
    {
      name: 'SequelizeDatabaseError',
      message: 'database failure',
      stack: 'SequelizeDatabaseError: database failure',
      original: {
        code: 'ER_CANT_AGGREGATE_2COLLATIONS',
        sql: 'SELECT sensitive_data FROM private_table',
      },
    },
    {},
    response,
    () => {},
  );

  const loggedMessage = logger.mock.calls[0].arguments[0];
  assert.equal(statusCode, 500);
  assert.match(loggedMessage, /ER_CANT_AGGREGATE_2COLLATIONS/);
  assert.doesNotMatch(loggedMessage, /SELECT sensitive_data/);
});
