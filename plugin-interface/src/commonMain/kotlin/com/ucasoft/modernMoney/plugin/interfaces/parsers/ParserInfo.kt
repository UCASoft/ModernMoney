package com.ucasoft.modernMoney.plugin.interfaces.parsers

import kotlinx.serialization.Serializable

@Serializable
data class ParserInfo(
    val numbers: List<String> = emptyList(),
    val packages: List<String> = emptyList()
)
