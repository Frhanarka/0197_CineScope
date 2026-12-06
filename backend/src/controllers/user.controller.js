// Profil (REQ-FILE-1) dan Kelola Pengguna khusus Admin (REQ-USR).
const pool = require('../config/db');
const AppError = require('../utils/AppError');
const asyncHandler = require('../utils/asyncHandler');
const { success } = require('../utils/response');
const { hashPassword } = require('../utils/hash');
const { validateUserCreate, validateUserUpdate } = require('../utils/user.validators');
const { parseId, escapeLike, searchTerm } = require('../utils/params');

// Kolom yang boleh keluar: password tidak pernah disertakan.
const PUBLIC_COLUMNS = 'user_id, nama, email, role';

async function assertEmailFree(email, exceptUserId = null) {
  const { rowCount } = await pool.query(
    'SELECT 1 FROM users WHERE lower(email) = $1 AND user_id IS DISTINCT FROM $2',
    [email, exceptUserId]
  );
  if (rowCount) {
    throw new AppError(409, 'Email sudah terdaftar', [{ field: 'email', message: 'Email sudah terdaftar' }]);
  }
}

// GET /users/me: nama, email, role akun yang sedang login (sudah dimuat oleh verifyJWT)
exports.me = (req, res) => success(res, req.user);

// REQ-USR-2, REQ-USR-5: daftar pengguna + cari nama atau email
exports.list = asyncHandler(async (req, res) => {
  const params = [];
  let where = '';
  const search = searchTerm(req.query.search);
  if (search) {
    params.push(`%${escapeLike(search)}%`);
    where = 'WHERE nama ILIKE $1 OR email ILIKE $1';
  }
  const { rows } = await pool.query(
    `SELECT ${PUBLIC_COLUMNS} FROM users ${where} ORDER BY nama ASC, user_id ASC`,
    params
  );
  success(res, rows);
});

// REQ-USR-1
exports.create = asyncHandler(async (req, res) => {
  const { errors, value } = validateUserCreate(req.body);
  if (errors.length) throw new AppError(400, 'Validasi gagal', errors);
  await assertEmailFree(value.email);

  const hash = await hashPassword(value.password);
  const { rows } = await pool.query(
    `INSERT INTO users (nama, email, password, role) VALUES ($1, $2, $3, $4)
     RETURNING ${PUBLIC_COLUMNS}`,
    [value.nama, value.email, hash, value.role]
  );
  success(res, rows[0], 'Pengguna ditambahkan', 201);
});

// REQ-USR-3
exports.update = asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  const { errors, value } = validateUserUpdate(req.body);
  if (errors.length) throw new AppError(400, 'Validasi gagal', errors);

  const current = await pool.query('SELECT role FROM users WHERE user_id = $1', [id]);
  if (!current.rowCount) throw new AppError(404, 'Pengguna tidak ditemukan');

  // Pengaman agar tidak ada Admin yang tanpa sengaja menurunkan rolenya sendiri dan terkunci.
  if (id === req.user.user_id && value.role !== current.rows[0].role) {
    throw new AppError(400, 'Tidak dapat mengubah role akun sendiri', [
      { field: 'role', message: 'Tidak dapat mengubah role akun sendiri' },
    ]);
  }
  await assertEmailFree(value.email, id);

  const params = [value.nama, value.email, value.role];
  let passwordSql = '';
  if (value.password) {
    params.push(await hashPassword(value.password));
    passwordSql = `, password = $${params.length}`;
  }
  params.push(id);
  const { rows } = await pool.query(
    `UPDATE users SET nama = $1, email = $2, role = $3${passwordSql}
      WHERE user_id = $${params.length} RETURNING ${PUBLIC_COLUMNS}`,
    params
  );
  success(res, rows[0], 'Pengguna diperbarui');
});

// REQ-USR-4: Admin tidak boleh menghapus akunnya sendiri (konfirmasi ada di klien).
// Watchlist dan ulasan milik pengguna yang dihapus ikut terhapus (CASCADE).
exports.remove = asyncHandler(async (req, res) => {
  const id = parseId(req.params.id);
  if (id === req.user.user_id) {
    throw new AppError(400, 'Tidak dapat menghapus akun sendiri');
  }
  const { rowCount } = await pool.query('DELETE FROM users WHERE user_id = $1', [id]);
  if (!rowCount) throw new AppError(404, 'Pengguna tidak ditemukan');
  success(res, null, 'Pengguna dihapus');
});
