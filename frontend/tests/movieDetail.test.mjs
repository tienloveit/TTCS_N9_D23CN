import assert from 'node:assert/strict';
import test from 'node:test';
import { addDaysToDateKey, cinemaTodayKey } from '../src/utils/cinemaTime.js';
import { find, loadPage, textContent } from './componentHarness.mjs';

test('guests see the schedule from public showtimes without loading the restricted room list', async () => {
  const tomorrow = addDaysToDateKey(cinemaTodayKey(), 1);
  const result = value => Promise.resolve({ data: { result: value } });
  const calls = [];
  const page = await loadPage('../src/pages/MovieDetail/MovieDetailPage.jsx', [], {
    movieApi: {
      getById: () => result({ movieId: 51, movieName: 'Phim thử' }),
      getRatings: () => result({ data: [] }),
    },
    showtimeApi: {
      getByMovie: id => result([{
        movieId: id, showtimeId: 10, status: 'OPEN', branchId: 1, branchName: 'Rạp Bắc',
        roomName: 'Phòng 4', screeningFormat: 'THREE_D', roomTechnology: 'IMAX',
        startTime: tomorrow + 'T09:00:00', availableSeats: 8,
      }]),
    },
    branchApi: { getAll: () => result([{ branchId: 1, city: 'Hà Nội' }]) },
    roomApi: { getAll: () => { calls.push('rooms'); return result([]); } },
  }, { params: { id: '51' }, auth: { isAuthenticated: false } });

  page.render();
  page.runEffects();
  await new Promise(resolve => setImmediate(resolve));
  assert.deepEqual(calls, []);
  const dates = find(page.render(), node => node.props.role === 'tab');
  dates[1].props.onClick();
  const schedule = textContent(page.render());
  for (const label of ['Hà Nội', 'Rạp Bắc', 'Phòng 4', '3D IMAX', '8 ghế trống']) {
    assert.ok(schedule.includes(label), label);
  }
});
