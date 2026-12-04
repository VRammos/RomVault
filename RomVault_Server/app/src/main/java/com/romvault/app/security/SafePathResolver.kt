package com.romvault.app.security

import android.content.Context
import android.os.Environment
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

object SafePathResolver {

    private const val PREFS_NAME = "jail_root_prefs"
    private const val KEY_JAIL_ROOT = "jail_root_path"

    @Volatile
    internal var overrideJailRootForTesting: Path? = null

    @Volatile
    private var currentJailRoot: Path? = null

    val ALLOWED_JAIL_ROOT: Path
        get() = overrideJailRootForTesting
            ?: currentJailRoot
            ?: getDefaultJailRoot().canonicalFile.toPath().normalize()

    private fun getDefaultJailRoot(): File {
        return try {
            val extDir = Environment.getExternalStorageDirectory()
            if (extDir != null) File(extDir, "ROMs") else File("/storage/emulated/0/ROMs")
        } catch (e: Exception) {
            File("/storage/emulated/0/ROMs")
        }
    }

    fun initJailRoot(context: Context?) {
        if (context == null) return
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedPath = prefs?.getString(KEY_JAIL_ROOT, null)
            val defaultRoot = getDefaultJailRoot()
            val fileToUse = if (!savedPath.isNullOrBlank()) File(savedPath) else defaultRoot
            val canonical = try {
                fileToUse.canonicalFile
            } catch (e: Exception) {
                defaultRoot.canonicalFile
            }
            currentJailRoot = canonical.toPath().normalize()
        } catch (e: Exception) {
            currentJailRoot = getDefaultJailRoot().canonicalFile.toPath().normalize()
        }
    }

    fun setJailRoot(context: Context?, directory: File): Boolean {
        val canonicalFile = try {
            directory.canonicalFile
        } catch (e: Exception) {
            return false
        }

        if (!canonicalFile.exists() || !canonicalFile.isDirectory) {
            return false
        }

        val canonicalPath = canonicalFile.path
        if (canonicalPath == "/" || canonicalFile.parent == null) {
            return false
        }

        val deviceInternalStorageRoot = try {
            Environment.getExternalStorageDirectory().canonicalFile
        } catch (e: Exception) {
            null
        }

        if (deviceInternalStorageRoot != null && canonicalFile == deviceInternalStorageRoot) {
            return false
        }

        val storageRoot = File("/storage").canonicalFile
        val emulatedRoot = File("/storage/emulated").canonicalFile
        if (canonicalFile == storageRoot || canonicalFile == emulatedRoot) {
            return false
        }

        val normalizedPath = canonicalFile.toPath().normalize()
        currentJailRoot = normalizedPath

        if (context != null) {
            try {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    ?.edit()
                    ?.putString(KEY_JAIL_ROOT, canonicalFile.absolutePath)
                    ?.apply()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return true
    }

    private fun isSyntacticallyInvalid(segments: List<String>): Boolean {
        if (segments.isEmpty()) return true
        for (segment in segments) {
            if (segment.isEmpty() || segment == "." || segment == "..") return true
            if (segment.contains('/') || segment.contains('\\') || segment.contains('\u0000') || segment.contains('%')) return true
            if (segment.startsWith('/')) return true
        }
        return false
    }

    private fun getBaseCanonicalPath(rootDir: File): Path? {
        return try {
            val base = rootDir.canonicalFile.toPath().normalize()
            val jail = ALLOWED_JAIL_ROOT
            if (!base.startsWith(jail)) {
                null
            } else {
                base
            }
        } catch (e: Exception) {
            null
        }
    }

    fun resolveForReadOrDelete(rootDir: File, segments: List<String>): File? {
        if (isSyntacticallyInvalid(segments)) return null

        val jail = ALLOWED_JAIL_ROOT
        val baseCanonicalPath = getBaseCanonicalPath(rootDir) ?: return null

        val relativePathString = segments.joinToString("/")
        val candidate = try {
            baseCanonicalPath.resolve(relativePathString).normalize()
        } catch (e: Exception) {
            return null
        }

        if (!candidate.startsWith(baseCanonicalPath) ||
            !candidate.startsWith(jail) ||
            candidate == baseCanonicalPath ||
            candidate == jail
        ) {
            return null
        }

        if (Files.isSymbolicLink(candidate)) return null

        if (Files.exists(candidate)) {
            val realTarget = try {
                candidate.toRealPath()
            } catch (e: Exception) {
                return null
            }
            if (!realTarget.startsWith(baseCanonicalPath) || !realTarget.startsWith(jail)) {
                return null
            }
        } else {
            var curr: Path? = candidate.parent
            while (curr != null) {
                if (Files.exists(curr)) {
                    if (Files.isSymbolicLink(curr)) return null
                    val realCurr = try {
                        curr.toRealPath()
                    } catch (e: Exception) {
                        return null
                    }
                    if (!realCurr.startsWith(baseCanonicalPath) || !realCurr.startsWith(jail)) return null
                }
                curr = curr.parent
            }
        }

        return candidate.toFile()
    }

    fun resolveForWrite(rootDir: File, segments: List<String>): File? {
        if (isSyntacticallyInvalid(segments)) return null

        val jail = ALLOWED_JAIL_ROOT
        val baseCanonicalPath = getBaseCanonicalPath(rootDir) ?: return null

        val relativePathString = segments.joinToString("/")
        val candidate = try {
            baseCanonicalPath.resolve(relativePathString).normalize()
        } catch (e: Exception) {
            return null
        }

        if (!candidate.startsWith(baseCanonicalPath) ||
            !candidate.startsWith(jail) ||
            candidate == baseCanonicalPath ||
            candidate == jail
        ) {
            return null
        }

        if (!validateWriteCandidate(candidate, baseCanonicalPath, jail)) return null

        val partCandidate = try {
            val parent = candidate.parent ?: return null
            parent.resolve("${candidate.fileName}.part").normalize()
        } catch (e: Exception) {
            return null
        }

        if (!partCandidate.startsWith(baseCanonicalPath) ||
            !partCandidate.startsWith(jail) ||
            partCandidate == baseCanonicalPath ||
            partCandidate == jail
        ) {
            return null
        }

        if (!validateWriteCandidate(partCandidate, baseCanonicalPath, jail)) return null

        return candidate.toFile()
    }

    private fun validateWriteCandidate(candidate: Path, baseCanonicalPath: Path, jail: Path): Boolean {
        if (Files.isSymbolicLink(candidate)) return false

        if (Files.exists(candidate)) {
            val realTarget = try {
                candidate.toRealPath()
            } catch (e: Exception) {
                return false
            }
            if (!realTarget.startsWith(baseCanonicalPath) || !realTarget.startsWith(jail)) {
                return false
            }
        } else {
            var curr: Path? = candidate.parent
            var existingAncestor: Path? = null
            while (curr != null) {
                if (Files.exists(curr)) {
                    if (Files.isSymbolicLink(curr)) {
                        return false
                    }
                    if (existingAncestor == null) {
                        existingAncestor = curr
                    }
                }
                curr = curr.parent
            }

            if (existingAncestor == null) return false

            val realAncestor = try {
                existingAncestor.toRealPath()
            } catch (e: Exception) {
                return false
            }

            if (!realAncestor.startsWith(baseCanonicalPath) || !realAncestor.startsWith(jail)) {
                return false
            }
        }

        return true
    }
}
