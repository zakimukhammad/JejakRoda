package com.ezlab.jejakroda.core.common

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

interface DateTimeProvider {
    fun today(): LocalDate
    fun nowMillis(): Long
    fun nowInstant(): Instant
    fun zoneId(): ZoneId
}

class SystemDateTimeProvider(
    private val clock: Clock = Clock.systemDefaultZone()
) : DateTimeProvider {
    override fun today(): LocalDate = LocalDate.now(clock)
    override fun nowMillis(): Long = clock.millis()
    override fun nowInstant(): Instant = clock.instant()
    override fun zoneId(): ZoneId = clock.zone
}
