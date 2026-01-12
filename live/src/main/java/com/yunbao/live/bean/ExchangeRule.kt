package com.yunbao.live.bean

data class ExchangeRule(
    val coin: Int,
    val id: Int,
    val name: String,
    val votes: Int,
    var selected: Boolean
)