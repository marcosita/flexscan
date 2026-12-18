package br.com.isol.flexscan.ui.theme

import java.util.Locale

object PtBrFormat {
    private val ptBr = Locale("pt", "BR")

    fun decimal(value: Number, decimals: Int = 1): String =
        String.format(ptBr, "%.${decimals}f", value.toDouble())

    fun signedDecimal(value: Number, decimals: Int = 2): String =
        String.format(ptBr, "%+.${decimals}f", value.toDouble())

    fun currency(value: Number): String =
        String.format(ptBr, "R$ %.2f", value.toDouble())
}

