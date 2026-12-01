package com.offlineplayer.music.playback

/** Команда сессии: включить или выключить пропуск тишины (значение в аргументе [ExtraSkipSilence]). */
const val ActionSetSkipSilence = "com.offlineplayer.music.SET_SKIP_SILENCE"
const val ExtraSkipSilence = "enabled"

/** Что произошло при добавлении трека в очередь из меню. */
enum class QueueAddResult {
    /** Очередь была пустой: трек сразу заиграл. */
    Started,

    /** Трек встал сразу после текущего. */
    PlayNext,

    /** Трек добавлен в конец очереди. */
    Added
}
