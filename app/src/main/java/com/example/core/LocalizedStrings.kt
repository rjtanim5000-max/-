package com.example.core

object L {
    fun pick(lang: AppLanguage, bn: String, en: String): String =
        if (lang == AppLanguage.BENGALI) bn else en

    val bangladeshDistricts = listOf(
        "সব জেলা" to "All Districts",
        "ঢাকা" to "Dhaka",
        "চট্টগ্রাম" to "Chattogram",
        "সিলেট" to "Sylhet",
        "রাজশাহী" to "Rajshahi",
        "খুলনা" to "Khulna",
        "বরিশাল" to "Barishal",
        "রংপুর" to "Rangpur",
        "ময়মনসিংহ" to "Mymensingh",
        "গাজীপুর" to "Gazipur",
        "নারায়ণগঞ্জ" to "Narayanganj",
        "নরসিংদী" to "Narsingdi",
        "কুমিল্লা" to "Cumilla",
        "কক্সবাজার" to "Cox's Bazar",
        "বগুড়া" to "Bogura",
        "যশোর" to "Jashore"
    )

    val bangladeshDivisions = listOf(
        "ঢাকা" to "Dhaka",
        "চট্টগ্রাম" to "Chattogram",
        "রাজশাহী" to "Rajshahi",
        "খুলনা" to "Khulna",
        "বরিশাল" to "Barishal",
        "সিলেট" to "Sylhet",
        "রংপুর" to "Rangpur",
        "ময়মনসিংহ" to "Mymensingh"
    )
}
