package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.data.ProductRepository
import kotlinx.coroutines.flow.StateFlow

class AdetselViewModel(
    private val repository: ProductRepository
) : ViewModel() {

    private val adetselSayimManager = AdetselSayimManager(
        repository = repository,
        scope = viewModelScope
    )

    // Adetsel Sayım Akışları
    val allAdetselKayitlari: StateFlow<List<AdetselKayit>> = adetselSayimManager.allAdetselKayitlari
    val yapilacakAdetselKayitlari: StateFlow<List<AdetselKayit>> = adetselSayimManager.yapilacakAdetselKayitlari
    val yapildiAdetselKayitlari: StateFlow<List<AdetselKayit>> = adetselSayimManager.yapildiAdetselKayitlari

    // Adetsel İşlem Metotları
    fun cleanDuplicatePendingAdetsel() = adetselSayimManager.cleanDuplicatePendingAdetsel()

    fun addToAdetsel(product: Product, onComplete: ((Boolean) -> Unit)? = null) =
        adetselSayimManager.addToAdetsel(product, 0, onComplete = onComplete)

    fun addToAdetsel(
        product: Product,
        sayilanAdet: Int,
        notlar: String = "",
        onComplete: ((Boolean) -> Unit)? = null
    ) = adetselSayimManager.addToAdetsel(product, sayilanAdet, notlar, onComplete)

    fun saveAdetselSayim(
        kayit: AdetselKayit,
        sonuc: String,
        fark: Int,
        sayilanAdet: Int = kayit.sayilanAdet,
        notlar: String = "",
        onComplete: (() -> Unit)? = null
    ) = adetselSayimManager.saveAdetselSayim(kayit, sonuc, fark, sayilanAdet, notlar, onComplete)

    fun updateAdetselSayilanAdet(
        kayit: AdetselKayit,
        newSayilanAdet: Int,
        notlar: String = kayit.notlar,
        onComplete: (() -> Unit)? = null
    ) = adetselSayimManager.updateAdetselSayilanAdet(kayit, newSayilanAdet, notlar, onComplete)

    fun undoAdetselKayit(kayit: AdetselKayit) = adetselSayimManager.undoAdetselKayit(kayit)

    fun deleteAdetselKayit(id: Int) = adetselSayimManager.deleteAdetselKayit(id)

    fun clearCompletedAdetselKayitlar() = adetselSayimManager.clearCompletedAdetselKayitlar()

    fun completePendingBatchAsTam(
        records: List<AdetselKayit>,
        onComplete: ((Int) -> Unit)? = null
    ) = adetselSayimManager.completePendingBatchAsTam(records, onComplete)

    fun saveDirectCount(
        product: Product,
        countedQty: Int,
        notlar: String = "",
        onComplete: (() -> Unit)? = null
    ) = adetselSayimManager.saveDirectCount(product, countedQty, notlar, onComplete)

    class Factory(private val repository: ProductRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdetselViewModel(repository) as T
        }
    }
}
