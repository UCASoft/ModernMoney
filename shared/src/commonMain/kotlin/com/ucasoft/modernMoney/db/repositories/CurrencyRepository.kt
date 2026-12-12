package com.ucasoft.modernMoney.db.repositories

import com.ucasoft.modernMoney.db.dto.CurrencyDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn

class CurrencyRepository(currencyDao: CurrencyDao, scope: CoroutineScope) {

    private val visibleCurrenciesFlow = currencyDao.visibleCurrencies()

    val visibleCurrencies = visibleCurrenciesFlow
        .stateIn(
            scope,
            SharingStarted.Lazily,
            emptyList()
        )

    suspend fun visibleCurrencies() = visibleCurrenciesFlow.first()
}