package com.bootcreator.studio.core.root

data class BootActivityRecord(
    val timestampMs: Long,
    val objectSha256: String,
    val name: String,
    val source: String,
    val status: String,
) {
    companion object {
        fun parseTsv(lines: List<String>): List<BootActivityRecord> =
            lines.mapNotNull { raw ->
                val parts = raw.split('\t')
                if (parts.size < 5) return@mapNotNull null
                val ts = parts[0].toLongOrNull() ?: 0L
                val sha = parts[1].trim()
                if (sha.isEmpty()) return@mapNotNull null
                BootActivityRecord(
                    timestampMs = ts,
                    objectSha256 = sha,
                    name = parts[2].trim(),
                    source = parts[3].trim(),
                    status = parts[4].trim(),
                )
            }.reversed()
    }
}

data class NextBootInfo(
    val objectSha256: String,
    val name: String,
    val source: String,
    val preparedAtMs: Long,
) {
    companion object {
        fun parseLine(line: String?): NextBootInfo? {
            if (line.isNullOrBlank()) return null
            val parts = line.trim().split('\t')
            if (parts.size < 3 || parts[0].isBlank()) return null
            return NextBootInfo(
                objectSha256 = parts[0].trim(),
                name = parts[1].trim(),
                source = parts[2].trim(),
                preparedAtMs = parts.getOrNull(3)?.toLongOrNull() ?: 0L,
            )
        }
    }
}
