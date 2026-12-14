package com.example.curtrack.model

enum class GoldInstrument(
    val symbol: String,
    val title: String,
    val quoteCurrency: String,
    val unit: String,
    val providerSource: String,
    val providerName: String
) {

    GRAM(
        symbol = "HASTRY_HKN",
        title = "Gram altın",
        quoteCurrency = "TRY",
        unit = "gram",
        providerSource = "hakandoviz",
        providerName = "Hakan Döviz"
    ),

    OUNCE(
        symbol = "XAUUSD",
        title = "Ons altın",
        quoteCurrency = "USD",
        unit = "troy ons",
        providerSource = "ScoreCM.com",
        providerName = "ScoreCM"
    ),

    QUARTER(
        symbol = "YENICEYREKALTIN_HKN",
        title = "Çeyrek altın",
        quoteCurrency = "TRY",
        unit = "adet",
        providerSource = "hakandoviz",
        providerName = "Hakan Döviz"
    );

    val priceSuffix: String
        get() = if (quoteCurrency == "USD") "$" else "₺"
}
