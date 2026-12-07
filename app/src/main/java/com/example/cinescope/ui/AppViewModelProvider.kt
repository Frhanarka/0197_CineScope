package com.example.cinescope.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cinescope.AppContainer
import com.example.cinescope.viewmodel.HomeViewModel
import com.example.cinescope.viewmodel.LoginViewModel
import com.example.cinescope.viewmodel.MovieDetailViewModel
import com.example.cinescope.viewmodel.ProfileViewModel
import com.example.cinescope.viewmodel.RegisterViewModel
import com.example.cinescope.viewmodel.WatchlistViewModel

/** Satu tempat untuk membuat semua ViewModel dengan dependensi dari AppContainer. */
object AppViewModelProvider {

    fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer { LoginViewModel(container.authRepository) }
        initializer { RegisterViewModel(container.authRepository) }
        initializer { ProfileViewModel(container.authRepository, container.tokenStore) }
        initializer { HomeViewModel(container.movieRepository) }
        initializer { WatchlistViewModel(container.watchlistRepository) }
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
