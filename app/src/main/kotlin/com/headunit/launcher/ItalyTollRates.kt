package com.headunit.launcher

import android.content.Context

/** The prices [ItalyTolls] and [PortugalTolls] work with (see [TollFile]). */
internal object ItalyTollRates {
    @Volatile var appCtx: Context? = null
    private val italy = TollFile("tolls-it.json", ItalyTolls::read) { it.updated }
    private val portugal = TollFile("tolls-pt.json", PortugalTolls::read) { it.updated }

    /** The rates to use, or null if they can't be read. Reads files: never on the main thread. */
    fun get(): ItalyTolls.Rates? = appCtx?.let { italy.get(it) }
    fun portugal(): PortugalTolls.Prices? = appCtx?.let { portugal.get(it) }
}
