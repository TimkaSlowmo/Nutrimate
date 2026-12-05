package kz.innotech.nutrimate.droid.data

/**
 * Адрес бесплатного сервера ИИ (Cloudflare Worker из папки server/), тот же, что у iOS (NutrikServer.swift).
 * Пустая строка — чат работает только офлайн (NutrikBrain).
 */
object NutrikServer {
    const val url = "https://nutrimate-nutrik.temirlanzaks.workers.dev"
}
