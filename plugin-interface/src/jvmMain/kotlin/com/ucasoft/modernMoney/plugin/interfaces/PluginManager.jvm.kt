package com.ucasoft.modernMoney.plugin.interfaces

import com.ucasoft.modernMoney.plugin.interfaces.imports.ImportPluginCallback
import com.ucasoft.modernMoney.plugin.interfaces.imports.ImportSource

actual class PluginManager {
    actual inline fun <reified T: PluginInfo> loadPlugins(): List<T> = emptyList()

    actual fun initImportPlugin(pluginInfo: PluginInfo, source: ImportSource?, callback: ImportPluginCallback) {
    }

    actual fun initParserPlugin(pluginInfo: PluginInfo, source: String) {
    }
}
