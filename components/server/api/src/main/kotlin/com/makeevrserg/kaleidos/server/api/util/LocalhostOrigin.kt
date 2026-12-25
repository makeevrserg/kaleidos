package com.makeevrserg.kaleidos.server.api.util

import java.net.URI

internal fun localhostOrigin(port: Int): String = "http://localhost:$port"

internal fun localhostPort(baseUrl: String): Int? {
    val noPort = 0
    val port = runCatching { URI(baseUrl).port }.getOrNull() ?: return null
    return port.takeIf { value -> value > noPort }
}
