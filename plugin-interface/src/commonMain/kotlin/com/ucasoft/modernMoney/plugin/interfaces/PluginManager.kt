package com.ucasoft.modernMoney.plugin.interfaces

import com.ucasoft.modernMoney.plugin.interfaces.imports.ImportPluginCallback
import com.ucasoft.modernMoney.plugin.interfaces.imports.ImportSource
import com.ucasoft.modernMoney.plugin.interfaces.parsers.ParserInfo

expect class PluginManager {
    inline fun <reified T> loadPlugins(): List<PluginInfo<T>>

    fun initImportPlugin(pluginInfo: PluginInfo<*>, source: ImportSource?, callback: ImportPluginCallback)

    fun initParserPlugin(pluginInfo: PluginInfo<ParserInfo>, source: String)
}