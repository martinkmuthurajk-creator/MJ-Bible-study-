package com.example.ui

import com.example.model.AppLanguage

fun AppLanguage.t(tamil: String, english: String): String =
    if (this == AppLanguage.TAMIL) tamil else english
