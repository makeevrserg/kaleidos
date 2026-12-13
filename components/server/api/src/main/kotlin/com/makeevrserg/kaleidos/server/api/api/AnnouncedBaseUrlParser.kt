package com.makeevrserg.kaleidos.server.api.api

interface AnnouncedBaseUrlParser {
    fun feed(text: String): String?

    fun start(): AnnouncedBaseUrlParser
}
