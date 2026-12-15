package com.ucasoft.modernMoney.plugin.interfaces

import com.ucasoft.modernMoney.plugin.interfaces.imports.ImportPluginCallback
import com.ucasoft.modernMoney.plugin.interfaces.imports.ImportSource
import com.ucasoft.modernMoney.plugin.interfaces.parsers.ParserInfo

actual class PluginManager {
    actual inline fun <reified T> loadPlugins(): List<PluginInfo<T>> = emptyList()

    actual fun initImportPlugin(pluginInfo: PluginInfo<*>, source: ImportSource?, callback: ImportPluginCallback) {
    }

    actual fun initParserPlugin(pluginInfo: PluginInfo<ParserInfo>, source: String) {
    }
}
