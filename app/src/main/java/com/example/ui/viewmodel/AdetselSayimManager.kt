package com.example.ui.viewmodel

import com.example.data.AdetselKayit
import com.example.data.Product
import com.example.data.ProductRepository
import com.example.ui.screens.adetsel.barcodeEqualsNormalized
import com.example.ui.screens.adetsel.isPlaceholderOrCodeName
import com.example.ui.screens.adetsel.resolveProductForAdetselSave
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Encapsulates Adetsel Sayım (Piece-based inventory counting) logic,
 * decoupling it from MainViewModel.
 */
class AdetselSayimManager(
    private val repository: ProductRepository,
    private val scope: CoroutineScope
) {
    val allAdetselKayitlari: StateFlow<List<AdetselKayit>> = repository.allAdetselKayitlari
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val yapilacakAdetselKayitlari: StateFlow<List<AdetselKayit>> = repository.yapilacakAdetselKayitlari
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val yapildiAdetselKayitlari: StateFlow<List<AdetselKayit>> = repository.yapildiAdetselKayitlari
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun cleanDuplicatePendingAdetsel() {
        scope.launch(Dispatchers.IO) {
            val pending = repository.getPendingAdetselKayitlarList()
            if (pending.size <= 1) return@launch

            val seenKeys = mutableSetOf<String>()
            for (item in pending) {
                val key = when {
                    item.barkod.isNotBlank() -> "B:${item.barkod.trim()}"
                    item.urunKodu.isNotBlank() -> "K:${item.urunKodu.trim()}"
                    item.productId > 0 -> "P:${item.productId}"
                    else -> "N:${item.urunAdi.trim().lowercase(java.util.Locale.forLanguageTag("tr-TR"))}"
                }
                if (seenKeys.contains(key)) {
                    repository.deleteAdetselKayitById(item.id)
                } else {
                    seenKeys.add(key)
                }
            }
        }
    }

    private fun matchesExistingRecord(existing: AdetselKayit, product: Product): Boolean {
        if (product.id > 0 && existing.productId == product.id) return true
        if (product.barkod.isNotBlank() && !product.barkod.startsWith("NO_BARCODE_") &&
            barcodeEqualsNormalized(existing.barkod, product.barkod)
        ) {
            return true
        }
        if (product.urunKodu.isNotBlank() && barcodeEqualsNormalized(existing.urunKodu, product.urunKodu)) {
            return true
        }
        if (product.urunAdi.isNotBlank() &&
            !isPlaceholderOrCodeName(product.urunAdi, product.barkod, product.urunKodu) &&
            existing.urunAdi.trim().equals(product.urunAdi.trim(), ignoreCase = true)
        ) {
            return true
        }
        return false
    }

    private suspend fun resolveProductWithoutFullScan(product: Product): Product {
        if (product.id > 0 &&
            !isPlaceholderOrCodeName(product.urunAdi, product.barkod, product.urunKodu) &&
            product.barkod.isNotBlank() &&
            product.urunKodu.isNotBlank()
        ) {
            return product.copy(
                urunAdi = product.urunAdi.trim(),
                barkod = product.barkod.trim(),
                urunKodu = product.urunKodu.trim(),
                kategori = product.kategori.trim()
            )
        }

        val targetedCandidates = buildList {
            if (product.id > 0) {
                repository.getProductById(product.id)?.let { add(it) }
            }
            val cleanBarcode = product.barkod.trim()
            if (cleanBarcode.isNotBlank() && !cleanBarcode.startsWith("NO_BARCODE_")) {
                addAll(repository.getProductsByBarcode(cleanBarcode))
            }
        }.distinctBy { it.id }

        if (targetedCandidates.isNotEmpty()) {
            val resolvedTargeted = resolveProductForAdetselSave(product, targetedCandidates)
            if (resolvedTargeted.urunAdi.isNotBlank() &&
                !isPlaceholderOrCodeName(
                    resolvedTargeted.urunAdi,
                    resolvedTargeted.barkod,
                    resolvedTargeted.urunKodu
                )
            ) {
                return resolvedTargeted
            }
        }

        val allProducts = repository.getProductListDirect()
        return resolveProductForAdetselSave(product, allProducts)
    }

    fun addToAdetsel(product: Product, onComplete: ((Boolean) -> Unit)? = null) {
        addToAdetsel(product, 0, onComplete = onComplete)
    }

    fun addToAdetsel(
        product: Product,
        sayilanAdet: Int,
        notlar: String = "",
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        scope.launch(Dispatchers.IO) {
            val resolvedProduct = resolveProductWithoutFullScan(product)
            val pendingList = repository.getPendingAdetselKayitlarList()

            // Check if already in pending adetsel list to prevent duplicates
            val existingPending = pendingList.find { existing ->
                matchesExistingRecord(existing, resolvedProduct)
            }

            if (existingPending != null) {
                val healedName = if (resolvedProduct.urunAdi.isNotBlank() &&
                    isPlaceholderOrCodeName(existingPending.urunAdi, existingPending.barkod, existingPending.urunKodu)
                ) {
                    resolvedProduct.urunAdi
                } else {
                    existingPending.urunAdi
                }

                if (sayilanAdet > 0 || healedName != existingPending.urunAdi || notlar.isNotBlank()) {
                    repository.updateAdetselKayit(
                        existingPending.copy(
                            urunAdi = healedName,
                            barkod = existingPending.barkod.ifBlank { resolvedProduct.barkod },
                            urunKodu = existingPending.urunKodu.ifBlank { resolvedProduct.urunKodu },
                            sayilanAdet = if (sayilanAdet > 0) sayilanAdet else existingPending.sayilanAdet,
                            notlar = if (notlar.isNotBlank()) notlar else existingPending.notlar,
                            islemTarihi = if (sayilanAdet > 0) System.currentTimeMillis() else existingPending.islemTarihi
                        )
                    )
                    withContext(Dispatchers.Main) {
                        onComplete?.invoke(sayilanAdet > 0)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        onComplete?.invoke(false)
                    }
                }
                return@launch
            }

            val code = if (resolvedProduct.urunKodu.isNotBlank()) resolvedProduct.urunKodu else resolvedProduct.barkod
            val now = System.currentTimeMillis()
            val kayit = AdetselKayit(
                productId = resolvedProduct.id,
                urunAdi = resolvedProduct.urunAdi,
                urunKodu = code,
                barkod = resolvedProduct.barkod,
                kategori = resolvedProduct.kategori,
                eklenmeTarihi = now,
                yapildiMi = false,
                sayimSonucu = "",
                sayilanAdet = maxOf(0, sayilanAdet),
                farkAdet = 0,
                beklenenAdet = 0,
                notlar = notlar,
                islemTarihi = if (sayilanAdet > 0) now else 0L
            )
            val id = repository.insertAdetselKayit(kayit)
            withContext(Dispatchers.Main) {
                onComplete?.invoke(id > 0)
            }
        }
    }

    fun saveAdetselSayim(
        kayit: AdetselKayit,
        sonuc: String,
        fark: Int,
        sayilanAdet: Int = kayit.sayilanAdet,
        notlar: String = "",
        onComplete: (() -> Unit)? = null
    ) {
        scope.launch(Dispatchers.IO) {
            val finalSayilan = maxOf(0, sayilanAdet)
            val healedName = if (isPlaceholderOrCodeName(kayit.urunAdi, kayit.barkod, kayit.urunKodu)) {
                resolveProductWithoutFullScan(
                    Product(
                        id = kayit.productId,
                        barkod = kayit.barkod,
                        urunKodu = kayit.urunKodu,
                        urunAdi = kayit.urunAdi,
                        kategori = kayit.kategori,
                        sktTarihi = 0L,
                        stokAdedi = 0
                    )
                ).urunAdi
            } else {
                kayit.urunAdi
            }

            val updated = kayit.copy(
                urunAdi = healedName,
                yapildiMi = true,
                sayimSonucu = sonuc,
                sayilanAdet = finalSayilan,
                farkAdet = fark,
                notlar = notlar,
                islemTarihi = System.currentTimeMillis()
            )
            repository.updateAdetselKayit(updated)
            withContext(Dispatchers.Main) {
                onComplete?.invoke()
            }
        }
    }

    fun updateAdetselSayilanAdet(
        kayit: AdetselKayit,
        newSayilanAdet: Int,
        notlar: String = kayit.notlar,
        onComplete: (() -> Unit)? = null
    ) {
        scope.launch(Dispatchers.IO) {
            val safeQty = maxOf(0, newSayilanAdet)
            val healedName = if (isPlaceholderOrCodeName(kayit.urunAdi, kayit.barkod, kayit.urunKodu)) {
                resolveProductWithoutFullScan(
                    Product(
                        id = kayit.productId,
                        barkod = kayit.barkod,
                        urunKodu = kayit.urunKodu,
                        urunAdi = kayit.urunAdi,
                        kategori = kayit.kategori,
                        sktTarihi = 0L,
                        stokAdedi = 0
                    )
                ).urunAdi
            } else {
                kayit.urunAdi
            }

            val updated = kayit.copy(
                urunAdi = healedName,
                sayilanAdet = safeQty,
                notlar = notlar,
                islemTarihi = System.currentTimeMillis()
            )
            repository.updateAdetselKayit(updated)
            withContext(Dispatchers.Main) {
                onComplete?.invoke()
            }
        }
    }

    fun undoAdetselKayit(kayit: AdetselKayit) {
        scope.launch(Dispatchers.IO) {
            val undone = kayit.copy(
                yapildiMi = false,
                sayimSonucu = "",
                sayilanAdet = 0,
                farkAdet = 0,
                islemTarihi = 0L
            )
            repository.updateAdetselKayit(undone)
        }
    }

    fun deleteAdetselKayit(id: Int) {
        scope.launch(Dispatchers.IO) {
            repository.deleteAdetselKayitById(id)
        }
    }

    fun clearCompletedAdetselKayitlar() {
        scope.launch(Dispatchers.IO) {
            repository.clearCompletedAdetselKayitlar()
        }
    }

    fun completePendingBatchAsTam(
        records: List<AdetselKayit>,
        onComplete: ((Int) -> Unit)? = null
    ) {
        if (records.isEmpty()) {
            onComplete?.invoke(0)
            return
        }
        scope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            var count = 0
            for (kayit in records) {
                if (!kayit.yapildiMi) {
                    repository.updateAdetselKayit(
                        kayit.copy(
                            yapildiMi = true,
                            sayimSonucu = "TAM",
                            farkAdet = 0,
                            sayilanAdet = maxOf(0, kayit.sayilanAdet),
                            islemTarihi = now
                        )
                    )
                    count++
                }
            }
            withContext(Dispatchers.Main) {
                onComplete?.invoke(count)
            }
        }
    }

    /**
     * Directly adds or updates a product count with the specified shelf quantity in the YAPILACAK list.
     * No DB stock comparison is performed; beklenenAdet and farkAdet are 0, sayimSonucu is "", and yapildiMi is false.
     */
    fun saveDirectCount(
        product: Product,
        countedQty: Int,
        notlar: String = "",
        onComplete: (() -> Unit)? = null
    ) {
        scope.launch(Dispatchers.IO) {
            val resolvedProduct = resolveProductWithoutFullScan(product)
            val safeQty = maxOf(0, countedQty)

            val allKayitlar = repository.getAllAdetselKayitlarList()
            val existingKayit = allKayitlar.find { existing ->
                matchesExistingRecord(existing, resolvedProduct)
            }

            if (existingKayit != null) {
                val healedName = if (resolvedProduct.urunAdi.isNotBlank() &&
                    isPlaceholderOrCodeName(existingKayit.urunAdi, existingKayit.barkod, existingKayit.urunKodu)
                ) {
                    resolvedProduct.urunAdi
                } else {
                    existingKayit.urunAdi
                }
                val keepDone = existingKayit.yapildiMi
                val newFark = if (keepDone) safeQty - existingKayit.beklenenAdet else 0
                val newSonuc = if (keepDone) {
                    when {
                        newFark == 0 -> "TAM"
                        newFark < 0 -> "EKSIK"
                        else -> "FAZLA"
                    }
                } else {
                    ""
                }
                val updated = existingKayit.copy(
                    urunAdi = healedName,
                    barkod = existingKayit.barkod.ifBlank { resolvedProduct.barkod },
                    urunKodu = existingKayit.urunKodu.ifBlank { resolvedProduct.urunKodu },
                    yapildiMi = keepDone,
                    sayimSonucu = newSonuc,
                    sayilanAdet = safeQty,
                    farkAdet = newFark,
                    beklenenAdet = if (keepDone) existingKayit.beklenenAdet else 0,
                    notlar = if (notlar.isNotBlank()) notlar else existingKayit.notlar,
                    islemTarihi = System.currentTimeMillis()
                )
                repository.updateAdetselKayit(updated)
            } else {
                val code = if (resolvedProduct.urunKodu.isNotBlank()) resolvedProduct.urunKodu else resolvedProduct.barkod
                val newKayit = AdetselKayit(
                    productId = resolvedProduct.id,
                    urunAdi = resolvedProduct.urunAdi,
                    urunKodu = code,
                    barkod = resolvedProduct.barkod,
                    kategori = resolvedProduct.kategori,
                    eklenmeTarihi = System.currentTimeMillis(),
                    yapildiMi = false,
                    sayimSonucu = "",
                    sayilanAdet = safeQty,
                    farkAdet = 0,
                    beklenenAdet = 0,
                    notlar = notlar,
                    islemTarihi = System.currentTimeMillis()
                )
                repository.insertAdetselKayit(newKayit)
            }

            withContext(Dispatchers.Main) {
                onComplete?.invoke()
            }
        }
    }
}
