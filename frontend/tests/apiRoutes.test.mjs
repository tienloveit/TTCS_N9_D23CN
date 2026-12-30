import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';
import vm from 'node:vm';

async function loadApi() {
  const context = vm.createContext({});
  const client = new vm.SyntheticModule(['default', 'API_BASE_URL'], function () {
    const methods = ['get', 'post', 'patch', 'put', 'delete'];
    this.setExport('default', Object.fromEntries(methods.map(method => [
      method, (path, ...args) => [method, path, ...JSON.parse(JSON.stringify(args))],
    ])));
    this.setExport('API_BASE_URL', 'http://example.test/api');
  }, { context });
  const source = await readFile(new URL('../src/api/index.js', import.meta.url), 'utf8');
  const module = new vm.SourceTextModule(source, { context });
  await module.link(() => client);
  await module.evaluate();
  return module.namespace;
}

test('booking commands use distinct routes and explicit refund decisions', async () => {
  const { bookingApi: api } = await loadApi();
  assert.deepEqual(api.getMyBookings(), ['get', '/users/me/bookings']);
  assert.deepEqual(api.cancel(5), ['post', '/bookings/5/cancel']);
  assert.deepEqual(api.applyPromotion(5, 'SALE'), ['put', '/bookings/5/promotion', { promotionCode: 'SALE' }]);
  assert.deepEqual(api.removePromotion(5), ['delete', '/bookings/5/promotion']);
  assert.deepEqual(api.requestRefund(5, 'reason'), ['post', '/bookings/5/refund-requests', { reason: 'reason' }]);
  assert.deepEqual(api.processRefund(5, false, 'note'), ['post', '/bookings/5/refund-decision', { approved: false, note: 'note' }]);
  assert.deepEqual(api.getRefunds(), ['get', '/refund-requests']);
});

test('account, movie, seat and gateway routes preserve the intended request bodies', async () => {
  const { authApi, userApi, movieApi, ticketApi, vnpayApi } = await loadApi();
  assert.equal(authApi.getGoogleLoginUrl(), 'http://example.test/api/oauth2/authorization/google');
  assert.deepEqual(userApi.register({}), ['post', '/auth/register', {}, { skipAuth: true }]);
  assert.deepEqual(userApi.updateMyInfo({}), ['patch', '/users/me', {}]);
  assert.deepEqual(userApi.updateStatus(1, 'ACTIVE'), ['patch', '/users/1/status', { status: 'ACTIVE' }]);
  assert.deepEqual(movieApi.getUpcoming(), ['get', '/movies', { params: { status: 'UPCOMING' } }]);
  assert.deepEqual(movieApi.rate(3, 5, 'ok'), ['put', '/movies/3/ratings/me', { score: 5, comment: 'ok' }]);
  assert.deepEqual(ticketApi.getByShowtimeId(2), ['get', '/showtimes/2/seat-map']);
  assert.deepEqual(vnpayApi.handleReturn({ a: 1 }), ['get', '/vnpay/return', { params: { a: 1 } }]);
});
