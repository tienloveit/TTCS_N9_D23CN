import axiosClient, { API_BASE_URL } from './axiosClient';

// ==================== AUTH ====================
export const authApi = {
  login: (data) => axiosClient.post('/auth/login', data, { skipAuth: true }),
  // Tokens go in the body, not a Bearer header: an expired access token must not trigger a
  // refresh here, and the backend needs the refresh token to end that session.
  logout: () => axiosClient.post('/auth/logout', {
    accessToken: localStorage.getItem('accessToken'),
    refreshToken: localStorage.getItem('refreshToken'),
  }, { skipAuth: true }),
  refresh: (refreshToken) => axiosClient.post('/auth/refresh', { refreshToken }, { skipAuth: true }),
  changePassword: (data) => axiosClient.post('/auth/change-password', data),
  forgotPassword: (email) => axiosClient.post('/auth/forgot-password', { email }, { skipAuth: true }),
  resetPassword: (data) => axiosClient.post('/auth/reset-password', data, { skipAuth: true }),
  getGoogleLoginUrl: () => `${API_BASE_URL}/oauth2/authorization/google`,
};

// ==================== USER ====================
export const userApi = {
  register: (data) => axiosClient.post('/auth/register', data, { skipAuth: true }),
  create: (data) => axiosClient.post('/users', data),
  getAll: (params) => axiosClient.get('/users', { params: { size: 1000, ...params } }),
  getById: (id) => axiosClient.get(`/users/${id}`),
  update: (id, data) => axiosClient.put(`/users/${id}`, data),
  delete: (id) => axiosClient.delete(`/users/${id}`),
  getMyInfo: () => axiosClient.get('/users/me'),
  updateMyInfo: (data) => axiosClient.patch('/users/me', data),
  updateStatus: (id, status) => axiosClient.patch(`/users/${id}/status`, { status }),
};

// ==================== MOVIE ====================
export const movieApi = {
  create: (data) => axiosClient.post('/movies', data),
  getAll: (params) => axiosClient.get('/movies', { params }),
  // Trang khách: lọc, sắp xếp, phân trang ở backend. params: movieName, status, genreId,
  // ageRating, sort (DEFAULT | RATING | NEWEST | DURATION), page (từ 1), size (tối đa 50).
  getCatalog: (params) => axiosClient.get('/movies/catalog', { params }),
  uploadMedia: (data) => axiosClient.post('/movies/media', data, { headers: { 'Content-Type': 'multipart/form-data' } }),
  getNowShowing: () => axiosClient.get('/movies', { params: { status: 'NOW_SHOWING' } }),
  getUpcoming: () => axiosClient.get('/movies', { params: { status: 'UPCOMING' } }),
  getById: (id) => axiosClient.get(`/movies/${id}`),
  getMyRating: (id) => axiosClient.get(`/movies/${id}/ratings/me`),
  // result: { data, page, size, totalElements, totalPages }, mới nhất trước.
  getRatings: (id, params) => axiosClient.get(`/movies/${id}/ratings`, { params }),
  rate: (id, score, comment) => axiosClient.put(`/movies/${id}/ratings/me`, { score, comment }),
  update: (id, data) => axiosClient.put(`/movies/${id}`, data),
  delete: (id) => axiosClient.delete(`/movies/${id}`),
};

// ==================== GENRE ====================
export const genreApi = {
  create: (data) => axiosClient.post('/genres', data),
  getAll: () => axiosClient.get('/genres'),
  update: (id, data) => axiosClient.put(`/genres/${id}`, data),
  delete: (id) => axiosClient.delete(`/genres/${id}`),
};

// ==================== DIRECTOR ====================
export const directorApi = {
  create: (data) => axiosClient.post('/directors', data),
  getAll: () => axiosClient.get('/directors'),
  getById: (id) => axiosClient.get(`/directors/${id}`),
  update: (id, data) => axiosClient.put(`/directors/${id}`, data),
  delete: (id) => axiosClient.delete(`/directors/${id}`),
};

// ==================== BRANCH ====================
export const branchApi = {
  create: (data) => axiosClient.post('/branches', data),
  getAll: () => axiosClient.get('/branches'),
  getById: (id) => axiosClient.get(`/branches/${id}`),
  update: (id, data) => axiosClient.put(`/branches/${id}`, data),
  delete: (id) => axiosClient.delete(`/branches/${id}`),
};

// ==================== ROOM ====================
export const roomApi = {
  create: (data) => axiosClient.post('/rooms', data),
  getAll: () => axiosClient.get('/rooms'),
  getById: (id) => axiosClient.get(`/rooms/${id}`),
  update: (id, data) => axiosClient.put(`/rooms/${id}`, data),
  delete: (id) => axiosClient.delete(`/rooms/${id}`),
};

// ==================== SEAT ====================
export const seatApi = {
  getByRoom: (roomId) => axiosClient.get(`/rooms/${roomId}/seats`),
  updateLayout: (roomId, data) => axiosClient.put(`/rooms/${roomId}/seat-layout`, data),
};

// ==================== SHOWTIME ====================
export const showtimeApi = {
  getAll: () => axiosClient.get('/showtimes'),
  getToday: () => axiosClient.get('/showtimes/today'),
  create: (data) => axiosClient.post('/showtimes', data),
  getById: (id) => axiosClient.get(`/showtimes/${id}`),
  getByMovie: (movieId) => axiosClient.get(`/movies/${movieId}/showtimes`),
  getByRoom: (roomId) => axiosClient.get(`/rooms/${roomId}/showtimes`),
  getByBranch: (branchId, date) => axiosClient.get(`/branches/${branchId}/schedule`, { params: { date } }),
  update: (id, data) => axiosClient.put(`/showtimes/${id}`, data),
  delete: (id) => axiosClient.delete(`/showtimes/${id}`),
};

// ==================== TICKET ====================
export const ticketApi = {
  getAll: () => axiosClient.get('/tickets'),
  getById: (id) => axiosClient.get(`/tickets/${id}`),
  getByShowtimeId: (showtimeId) => axiosClient.get(`/showtimes/${showtimeId}/seat-map`),
  update: (id, data) => axiosClient.put(`/tickets/${id}`, data),
  checkIn: (data) => axiosClient.post('/tickets/check-in', data),
  checkInByQRImage: (file) => {
    const formData = new FormData();
    formData.append('qrImage', file);
    return axiosClient.post('/tickets/check-in/qr-image', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
};

// ==================== FOOD ====================
export const foodApi = {
  getAll: () => axiosClient.get('/foods'),
  getAllAdmin: () => axiosClient.get('/admin/foods'),
  getById: (id) => axiosClient.get(`/foods/${id}`),
  create: (data) => axiosClient.post('/foods', data),
  update: (id, data) => axiosClient.put(`/foods/${id}`, data),
  delete: (id) => axiosClient.delete(`/foods/${id}`),
};

// ==================== BOOKING ====================
export const bookingApi = {
  create: (data) => axiosClient.post('/bookings', data),
  staffCreate: (data) => axiosClient.post('/staff/bookings', data),
  // Danh sách đơn quản lý theo trang: { q, status, paymentStatus, branchId, from, to,
  // showtimeDate, checkedInDate, page (từ 1), size } → { data, totalElements, totalPages, summary }.
  search: (params) => axiosClient.get('/bookings', { params }),
  getById: (id) => axiosClient.get(`/bookings/${id}`),
  getMyBookings: () => axiosClient.get('/users/me/bookings'),
  getMyBookingById: (id) => axiosClient.get(`/users/me/bookings/${id}`),
  cancel: (id) => axiosClient.post(`/bookings/${id}/cancel`),
  applyPromotion: (id, promotionCode) =>
    axiosClient.put(`/bookings/${id}/promotion`, { promotionCode }),
  removePromotion: (id) => axiosClient.delete(`/bookings/${id}/promotion`),
  requestRefund: (id, reason) =>
    axiosClient.post(`/bookings/${id}/refund-requests`, { reason }),
  processRefund: (id, approved, note) =>
    axiosClient.post(`/bookings/${id}/refund-decision`, { approved, note }),
  getRefunds: () => axiosClient.get('/refund-requests'),
};

// ==================== ADMIN ANALYTICS ====================
export const analyticsApi = {
  getDashboard: (params) => axiosClient.get('/admin/analytics/dashboard', { params }),
};

export const operationsApi = {
  getDailyReport: (params) => axiosClient.get('/admin/reports/operations', { params }),
};

export const reportsApi = {
  getRevenue: (params) => axiosClient.get('/admin/reports/revenue', { params }),
  exportRevenue: (params) =>
    axiosClient.get('/admin/reports/revenue.xlsx', { params, responseType: 'blob' }),
  exportOperations: (params) =>
    axiosClient.get('/admin/reports/operations.xlsx', { params, responseType: 'blob' }),
};

export const notificationApi = {
  getAll: () => axiosClient.get('/notifications'),
  getUnreadCount: () => axiosClient.get('/notifications/unread-count'),
  markRead: (id) => axiosClient.post(`/notifications/${id}/read`),
};

export const auditLogApi = {
  getRecent: () => axiosClient.get('/admin/audit-logs'),
};

export const systemSettingsApi = {
  getAll: () => axiosClient.get('/admin/settings'),
  update: (settingKey, data) => axiosClient.put(`/admin/settings/${settingKey}`, data),
};

// ==================== STAFF OPERATIONS ====================
export const staffApi = {
  getDashboard: () => axiosClient.get('/staff/dashboard'),
  /** Tra cứu khách tại quầy theo email/SĐT; trả thông tin đã che bớt để nhân viên xác nhận. */
  lookupCustomer: ({ email, phone }) =>
    axiosClient.get('/staff/customers/lookup', { params: { email: email || undefined, phone: phone || undefined } }),
};

// ==================== PROMOTION ====================
export const promotionApi = {
  getAll: () => axiosClient.get('/promotions'),
  getAvailable: () => axiosClient.get('/promotions/available'),
  create: (data) => axiosClient.post('/promotions', data),
  update: (id, data) => axiosClient.put(`/promotions/${id}`, data),
  delete: (id) => axiosClient.delete(`/promotions/${id}`),
  validate: (data) => axiosClient.post('/promotions/validate', data),
};

// ==================== VNPAY ====================
export const vnpayApi = {
  createPaymentUrl: (data) => axiosClient.post('/vnpay/payment-url', data),
  handleReturn: (params) => axiosClient.get('/vnpay/return', { params }),
  queryTransaction: (data) => axiosClient.post('/vnpay/transaction-query', data),
  refund: (data) => axiosClient.post('/vnpay/refund', data),
};

export default axiosClient;
