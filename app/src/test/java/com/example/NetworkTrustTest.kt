package com.example

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

class NetworkTrustTest {
    @Test
    fun modernRootsBundleContainsGitHubAndGoogleRoots() {
        val rootsFile = listOf(
            File("src/main/res/raw/modern_roots.pem"),
            File("app/src/main/res/raw/modern_roots.pem")
        ).first { it.exists() }

        val cf = CertificateFactory.getInstance("X.509")
        val certs = rootsFile.inputStream().use { cf.generateCertificates(it) }
            .filterIsInstance<X509Certificate>()

        val subjects = certs.map { it.subjectX500Principal.name }
        assertTrue("Expected at least 10 root certs, got ${certs.size}", certs.size >= 10)
        assertTrue("Missing ISRG Root X1", subjects.any { it.contains("ISRG Root X1") })
        assertTrue(
            "Missing Sectigo Root E46",
            subjects.any { it.contains("Sectigo Public Server Authentication Root E46") }
        )
    }
}
