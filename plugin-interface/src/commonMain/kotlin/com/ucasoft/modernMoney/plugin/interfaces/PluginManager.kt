package com.ucasoft.modernMoney.plugin.interfaces

import com.ucasoft.modernMoney.plugin.interfaces.imports.ImportPluginCallback
import com.ucasoft.modernMoney.plugin.interfaces.imports.ImportSource

expect class PluginManager {
    inline fun <reified T : PluginInfo> loadPlugins(): List<T>

    fun initImportPlugin(pluginInfo: PluginInfo, source: ImportSource?, callback: ImportPluginCallback)

    fun initParserPlugin(pluginInfo: PluginInfo, source: String)
}