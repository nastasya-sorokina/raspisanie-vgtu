package org.sorokina.project.preferences

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.databasesDir
import io.github.vinceglb.filekit.path

actual fun appDatabasesDirPath(): String = FileKit.databasesDir.path
