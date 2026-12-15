package com.ucasoft.modernMoney.plugin.interfaces.parsers.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
actual class ParserTransaction actual constructor(
    val date: Long,
    val amount: Double,
    val account: String?,
    val card: String?,
    val currency: String?,
    val payee: String?,
    val payeeAmount: Double?,
    val payeeCurrency: String?
) : Parcelable