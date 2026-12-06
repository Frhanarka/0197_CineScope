const express = require('express');
const cors = require('cors');
const { success } = require('./utils/response');
const { notFound, errorHandler } = require('./middleware/errorHandler');

const app = express();

app.use(cors());
app.use(express.json({ limit: '1mb' }));

app.get('/api/health', (req, res) => success(res, { status: 'ok' }, 'CineScope API berjalan'));

const reviewRoutes = require('./routes/review.routes');

app.use('/api/auth', require('./routes/auth.routes'));
app.use('/api/users', require('./routes/user.routes'));
app.use('/api/genres', require('./routes/genre.routes'));
app.use('/api/movies/:movieId/reviews', reviewRoutes.movieReviews);
app.use('/api/movies', require('./routes/movie.routes'));
app.use('/api/reviews', reviewRoutes.reviews);
app.use('/api/watchlist', require('./routes/watchlist.routes'));
app.use('/api/tmdb', require('./routes/tmdb.routes'));

app.use(notFound);
app.use(errorHandler);

module.exports = app;
