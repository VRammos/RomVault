package com.romvault.app.security

import java.io.File
import java.nio.file.Files
import java.nio.file.Path

object SafePathResolver {

    @Volatile
    internal var overrideJailRootForTesting: Path? = null

    val ALLOWED_JAIL_ROOT: Path
        get() = overrideJailRootForTesting ?: File("/storage/emulated/0/ROMs").canonicalFile.toPath().normalize()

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
