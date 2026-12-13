package com.aprifinance.app.feature.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.aprifinance.app.core.data.AppContainer

class AppViewModelFactory(
  private val container: AppContainer,
  private val creator: (AppContainer) -> ViewModel,
) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    return creator(container) as T
  }
}
