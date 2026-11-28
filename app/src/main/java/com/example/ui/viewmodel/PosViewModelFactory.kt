package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.repository.PosRepository

class PosViewModelFactory(
    private val repository: PosRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(BerandaViewModel::class.java) -> BerandaViewModel(repository) as T
            modelClass.isAssignableFrom(KasirViewModel::class.java) -> KasirViewModel(repository) as T
            modelClass.isAssignableFrom(MenuViewModel::class.java) -> MenuViewModel(repository) as T
            modelClass.isAssignableFrom(BahanViewModel::class.java) -> BahanViewModel(repository) as T
            modelClass.isAssignableFrom(HistoriViewModel::class.java) -> HistoriViewModel(repository) as T
            modelClass.isAssignableFrom(PengaturanViewModel::class.java) -> PengaturanViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
