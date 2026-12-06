// Validasi Kelola Pengguna (REQ-USR) oleh Admin.
const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const ROLES = ['User', 'Admin'];

const text = (v) => (typeof v === 'string' ? v.trim() : '');

function checkCommon(b, errors) {
  const nama = text(b.nama);
  const email = text(b.email).toLowerCase();

  if (!nama) errors.push({ field: 'nama', message: 'Nama wajib diisi' });
  else if (nama.length > 100) errors.push({ field: 'nama', message: 'Nama maksimal 100 karakter' });

  if (!email) errors.push({ field: 'email', message: 'Email wajib diisi' });
  else if (!EMAIL_RE.test(email)) errors.push({ field: 'email', message: 'Format email tidak valid' });
  else if (email.length > 100) errors.push({ field: 'email', message: 'Email maksimal 100 karakter' });

  return { nama, email };
}

function checkPassword(password, errors) {
  if (password.length < 6) errors.push({ field: 'password', message: 'Password minimal 6 karakter' });
  else if (Buffer.byteLength(password, 'utf8') > 72) {
    errors.push({ field: 'password', message: 'Password maksimal 72 karakter' });
  }
}

// POST /users: role opsional (default User), password wajib
function validateUserCreate(body) {
  const b = body || {};
  const errors = [];
  const { nama, email } = checkCommon(b, errors);
  const password = typeof b.password === 'string' ? b.password : '';
  const role = b.role === undefined || b.role === null || b.role === '' ? 'User' : text(b.role);

  if (!password) errors.push({ field: 'password', message: 'Password wajib diisi' });
  else checkPassword(password, errors);

  if (!ROLES.includes(role)) errors.push({ field: 'role', message: 'Role harus "User" atau "Admin"' });

  return { errors, value: { nama, email, password, role } };
}

// PUT /users/:id: nama, email, role wajib; password opsional (kosong = tidak diubah)
function validateUserUpdate(body) {
  const b = body || {};
  const errors = [];
  const { nama, email } = checkCommon(b, errors);
  const role = text(b.role);
  const password = typeof b.password === 'string' ? b.password : '';

  if (!role) errors.push({ field: 'role', message: 'Role wajib diisi' });
  else if (!ROLES.includes(role)) errors.push({ field: 'role', message: 'Role harus "User" atau "Admin"' });

  if (password !== '') checkPassword(password, errors);

  return { errors, value: { nama, email, role, password: password || null } };
}

module.exports = { validateUserCreate, validateUserUpdate };
