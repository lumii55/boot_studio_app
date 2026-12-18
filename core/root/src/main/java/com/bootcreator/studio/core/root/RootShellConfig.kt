package com.bootcreator.studio.core.root

import com.topjohnwu.superuser.Shell

object RootShellConfig {
    fun initialize(verboseLogging: Boolean) {
        Shell.enableVerboseLogging = verboseLogging
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(15L),
        )
    }
}
