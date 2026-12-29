package com.example.cinescope.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cinescope.AppContainer
import com.example.cinescope.viewmodel.AdminGenresViewModel
import com.example.cinescope.viewmodel.AdminMoviesViewModel
import com.example.cinescope.viewmodel.AdminUsersViewModel
import com.example.cinescope.viewmodel.ExportedFilesViewModel
import com.example.cinescope.viewmodel.HomeViewModel
import com.example.cinescope.viewmodel.LoginViewModel
import com.example.cinescope.viewmodel.MovieDetailViewModel
import com.example.cinescope.viewmodel.ProfileViewModel
import com.example.cinescope.viewmodel.RegisterViewModel
import com.example.cinescope.viewmodel.TmdbImportViewModel
import com.example.cinescope.viewmodel.WatchlistViewModel

/** Satu tempat untuk membuat semua ViewModel dengan dependensi dari AppContainer. */
object AppViewModelProvider {

    fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer { LoginViewModel(container.authRepository) }
        initializer { RegisterViewModel(container.authRepository) }
        initializer {
            ProfileViewModel(
                authRepository = container.authRepository,
                tokenStore = container.tokenStore,
                watchlistRepository = container.watchlistRepository,
                photoStorage = container.photoStorage,
                fileStorage = container.fileStorage
            )
        }
        initializer { ExportedFilesViewModel(container.fileStorage) }
        initializer { HomeViewModel(container.movieRepository, container.tokenStore) }
        initializer { WatchlistViewModel(container.watchlistRepository) }

        // Menu Admin
        initializer { AdminGenresViewModel(container.genreRepository) }
        initializer { AdminUsersViewModel(container.userRepository, container.tokenStore) }
        initializer { AdminMoviesViewModel(container.movieRepository) }
        initializer { TmdbImportViewModel(container.tmdbRepository, container.genreRepository) }
    }

    /** ViewModel detail butuh id film, jadi dibuat dengan factory tersendiri. */
    fun movieDetailFactory(container: AppContainer, movieId: Int): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                MovieDetailViewModel(
                    movieId = movieId,
                    movieRepository = container.movieRepository,
                    reviewRepository = container.reviewRepository,
                    watchlistRepository = container.watchlistRepository,
                    tokenStore = container.tokenStore
                )
            }
        }
}
