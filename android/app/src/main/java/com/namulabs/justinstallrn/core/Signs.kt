// 누가 서명했는지 읽기 (apksig) · 이 폰에서 쓸 서명 열쇠 만들기
package com.namulabs.justinstallrn.core

import com.android.apksig.ApkVerifier
import com.namulabs.justinstallrn.core.Packs.hex
import java.io.ByteArrayInputStream
import java.io.File
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** ok = 파일이 서명한 뒤 바뀌지 않았음. ids = 서명 인증서의 SHA-256 */
class Signed(val ok: Boolean, val ids: Set<String>, val names: List<String>, val schemes: List<String>, val error: String?)

object Signs {
    fun read(f: File, minSdk: Int = 0): Signed = try {
        val r = ApkVerifier.Builder(f).apply { if (minSdk > 0) setMinCheckedPlatformVersion(minSdk) }.build().verify()
        Signed(r.isVerified, r.signerCertificates.map { id(it) }.toSet(), r.signerCertificates.map { it.subjectX500Principal.name }, buildList { if (r.isVerifiedUsingV1Scheme) add("v1"); if (r.isVerifiedUsingV2Scheme) add("v2"); if (r.isVerifiedUsingV3Scheme) add("v3"); if (r.isVerifiedUsingV31Scheme) add("v3.1") }, r.errors.firstOrNull()?.toString())
    } catch (e: Exception) { Signed(false, emptySet(), emptyList(), emptyList(), e.message) }
    fun id(c: X509Certificate) = MessageDigest.getInstance("SHA-256").digest(c.encoded).hex()
}

class SignKey(val key: PrivateKey, val cert: X509Certificate) {
    val id get() = Signs.id(cert)
    fun export(password: CharArray): ByteArray { val ks = KeyStore.getInstance("PKCS12").apply { load(null, null); setKeyEntry("justinstallrn", key, password, arrayOf(cert)) }; return java.io.ByteArrayOutputStream().also { ks.store(it, password) }.toByteArray() }

    companion object {
        fun create(name: String, now: Date = Date()): SignKey {
            val kp = KeyPairGenerator.getInstance("RSA").apply { initialize(3072) }.generateKeyPair()
            val alg = der(0x30, oid(1, 2, 840, 113549, 1, 1, 11), der(5)); val cn = der(0x30, der(0x31, der(0x30, oid(2, 5, 4, 3), der(0x0C, name.toByteArray()))))
            fun time(d: Date, long: Boolean) = der(if (long) 0x18 else 0x17, SimpleDateFormat(if (long) "yyyyMMddHHmmss'Z'" else "yyMMddHHmmss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(d).toByteArray())
            val tbs = der(0x30, der(0xA0, int(BigInteger.valueOf(2))), int(BigInteger(120, SecureRandom()).setBit(100)), alg, cn, der(0x30, time(Date(now.time - 86400_000L), false), time(Date(now.time + 40L * 365 * 86400_000L), true)), cn, kp.public.encoded)
            val sig = Signature.getInstance("SHA256withRSA").run { initSign(kp.private); update(tbs); sign() }
            return SignKey(kp.private, CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(der(0x30, tbs, alg, der(3, byteArrayOf(0), sig)))) as X509Certificate)
        }
        fun import(data: ByteArray, password: CharArray): SignKey {
            try {
                val ks = KeyStore.getInstance("PKCS12").apply { load(ByteArrayInputStream(data), password) }
                val a = ks.aliases().toList().first { ks.isKeyEntry(it) }; return SignKey(ks.getKey(a, password) as PrivateKey, ks.getCertificate(a) as X509Certificate)
            } catch (e: Exception) { throw Say("열쇠 파일을 열지 못했습니다. 암호가 맞는지, .p12 파일인지 확인해 주세요", "Couldn't open the key file. Check the password and that it is a .p12 file") }
        }
        private fun der(tag: Int, vararg p: ByteArray): ByteArray { val n = p.sumOf { it.size }; val len = if (n < 128) byteArrayOf(n.toByte()) else BigInteger.valueOf(n.toLong()).toByteArray().dropWhile { it == 0.toByte() }.toByteArray().let { byteArrayOf((0x80 or it.size).toByte()) + it }; return p.fold(byteArrayOf(tag.toByte()) + len) { a, b -> a + b } }
        private fun int(v: BigInteger) = der(2, v.toByteArray())
        private fun oid(vararg v: Int): ByteArray { val o = ArrayList<Byte>(); o += (v[0] * 40 + v[1]).toByte(); for (x in v.drop(2)) { val t = ArrayList<Byte>(); var y = x; t += (y and 0x7f).toByte(); y = y ushr 7; while (y > 0) { t += (y and 0x7f or 0x80).toByte(); y = y ushr 7 }; o += t.reversed() }; return der(6, o.toByteArray()) }
    }
}
