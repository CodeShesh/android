package net.shesh.android.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

fun SheshCore.accessRevocations(): Flow<Unit> =
    combine(accountUnlinked, snapshot) { unlinked, snapshot -> unlinked != null || (snapshot?.codesLock ?: CodesLock.NONE) != CodesLock.NONE }
        .distinctUntilChanged()
        .filter { it }
        .map { }
