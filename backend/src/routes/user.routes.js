const router = require('express').Router();
const user = require('../controllers/user.controller');
const { verifyJWT } = require('../middleware/auth');
const { requireAdmin } = require('../middleware/role');

router.use(verifyJWT);

router.get('/me', user.me);                               // semua user login (harus sebelum /:id)

// Kelola Pengguna: khusus Admin
router.get('/', requireAdmin, user.list);
router.post('/', requireAdmin, user.create);
router.put('/:id', requireAdmin, user.update);
router.delete('/:id', requireAdmin, user.remove);

module.exports = router;
