package com.combustiblelemonlabs.pingring.data

/**
 * One process-wide holder for a replaceable repository.
 *
 * Replacing an owner stops the outgoing instance *before* the incoming one is
 * published, so two radio stacks can never be live at the same time and no
 * reader can observe a half-reconfigured owner.
 */
class RepositoryOwner<T>(private val onReplace: (T?) -> Unit) {
    @Volatile
    var current: T? = null
        private set

    @Synchronized
    fun replace(next: T): T {
        val previous = current
        onReplace(previous)
        current = next
        return next
    }

    @Synchronized
    fun clear() {
        val previous = current
        current = null
        onReplace(previous)
    }
}
