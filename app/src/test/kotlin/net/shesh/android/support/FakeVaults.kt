package net.shesh.android.support

import kotlinx.coroutines.runBlocking
import net.shesh.android.core.Code
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario

const val MASTER_PASSWORD = "correct horse battery"

fun unlockedFakeCore(scenario: FakeScenario = FakeScenario.LOCAL): FakeCore = FakeCore(latencyMillis = 0).apply {
    applyScenario(scenario)
    runBlocking { createVault(MASTER_PASSWORD) }
}

fun FakeCore.codes(): List<Code> = snapshot.value?.codes.orEmpty()

fun FakeCore.code(label: String): Code = codes().single { it.label == label }

fun <T> blocking(block: suspend () -> T): T = runBlocking { block() }
