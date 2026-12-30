/*
 * -------------------------------- MIT License --------------------------------
 * 
 * Copyright (c) 2027 SNF4J contributors
 * 
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * 
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 * 
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 *
 * -----------------------------------------------------------------------------
 */
package org.snf4j.tls.crypto;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.RSAKeyGenParameterSpec;
import java.util.Arrays;

import org.junit.Assume;
import org.junit.Test;
import org.snf4j.tls.CommonTest;

public class MLKEMKeyExchangeTest extends CommonTest {

	@Test
	public void testIsImplemented() {
		assertEquals(JAVA24, MLKEMKeyExchange.ML_KEM_512.isImplemented());
		assertEquals(JAVA24, MLKEMKeyExchange.ML_KEM_768.isImplemented());
		assertEquals(JAVA24, MLKEMKeyExchange.ML_KEM_1024.isImplemented());
	}
	
	@Test
	public void testGetAlgorithm() {
		assertEquals("ML-KEM-512", MLKEMKeyExchange.ML_KEM_512.getAlgorithm());
		assertEquals("ML-KEM-768", MLKEMKeyExchange.ML_KEM_768.getAlgorithm());
		assertEquals("ML-KEM-1024", MLKEMKeyExchange.ML_KEM_1024.getAlgorithm());
	}
	
	@Test
	public void testGenerateKeyPair() throws Exception {
		Assume.assumeTrue(JAVA24);
		
		MLKEMKeyExchange kex = MLKEMKeyExchange.ML_KEM_512;
		KeyPair keyPair = kex.generateKeyPair(RANDOM);
		byte[] bytes = keyPair.getPublic().getEncoded();
		assertEquals(22 + 800, bytes.length);
		assertEquals(800, kex.getRawKey(keyPair.getPublic()).length);
		assertArrayEquals(Arrays.copyOfRange(bytes, 22, bytes.length), kex.getRawKey(keyPair.getPublic()));
		
		kex = MLKEMKeyExchange.ML_KEM_768;
		keyPair = kex.generateKeyPair(RANDOM);
		bytes = keyPair.getPublic().getEncoded();
		assertEquals(22 + 1184, bytes.length);
		assertEquals(1184, kex.getRawKey(keyPair.getPublic()).length);
		assertArrayEquals(Arrays.copyOfRange(bytes, 22, bytes.length), kex.getRawKey(keyPair.getPublic()));

		kex = MLKEMKeyExchange.ML_KEM_1024;
		keyPair = kex.generateKeyPair(RANDOM);
		bytes = keyPair.getPublic().getEncoded();
		assertEquals(22 + 1568, bytes.length);		
		assertEquals(1568, kex.getRawKey(keyPair.getPublic()).length);
		assertArrayEquals(Arrays.copyOfRange(bytes, 22, bytes.length), kex.getRawKey(keyPair.getPublic()));
	}
	
	@Test
	public void testGenerateKeyPairWithPublicKey() throws Exception {
		Assume.assumeTrue(JAVA24);
		
		MLKEMKeyExchange kex = MLKEMKeyExchange.ML_KEM_512;
		KeyPair cliKeys = kex.generateKeyPair(RANDOM);
		KeyPair srvKeys = kex.generateKeyPair(cliKeys.getPublic(), RANDOM);
		byte[] srvSecret = kex.generateSecret(srvKeys.getPrivate(), cliKeys.getPublic(), RANDOM);
		byte[] cliSecret = kex.generateSecret(cliKeys.getPrivate(), srvKeys.getPublic(), RANDOM);
		assertArrayEquals(srvSecret, cliSecret);
		assertEquals(800, kex.getRawKey(cliKeys.getPublic()).length);
		assertEquals(768, kex.getRawKey(srvKeys.getPublic()).length);

		kex = MLKEMKeyExchange.ML_KEM_768;
		cliKeys = kex.generateKeyPair(RANDOM);
		srvKeys = kex.generateKeyPair(cliKeys.getPublic(), RANDOM);
		srvSecret = kex.generateSecret(srvKeys.getPrivate(), cliKeys.getPublic(), RANDOM);
		cliSecret = kex.generateSecret(cliKeys.getPrivate(), srvKeys.getPublic(), RANDOM);
		assertArrayEquals(srvSecret, cliSecret);
		assertEquals(1184, kex.getRawKey(cliKeys.getPublic()).length);
		assertEquals(1088, kex.getRawKey(srvKeys.getPublic()).length);

		kex = MLKEMKeyExchange.ML_KEM_1024;
		cliKeys = kex.generateKeyPair(RANDOM);
		srvKeys = kex.generateKeyPair(cliKeys.getPublic(), RANDOM);
		srvSecret = kex.generateSecret(srvKeys.getPrivate(), cliKeys.getPublic(), RANDOM);
		cliSecret = kex.generateSecret(cliKeys.getPrivate(), srvKeys.getPublic(), RANDOM);
		assertArrayEquals(srvSecret, cliSecret);
		assertEquals(1568, kex.getRawKey(cliKeys.getPublic()).length);
		assertEquals(1568, kex.getRawKey(srvKeys.getPublic()).length);
	}
	
	@Test
	public void testGenerateKey() throws Exception {
		Assume.assumeTrue(JAVA24);

		MLKEMKeyExchange kex = MLKEMKeyExchange.ML_KEM_512;
		KeyPair keyPair = kex.generateKeyPair(RANDOM);
		byte[] rawKey = kex.getRawKey(keyPair.getPublic());
		assertArrayEquals(keyPair.getPublic().getEncoded(), kex.generateKey(rawKey, false).getEncoded());
		
		kex = MLKEMKeyExchange.ML_KEM_768;
		keyPair = kex.generateKeyPair(RANDOM);
		rawKey = kex.getRawKey(keyPair.getPublic());
		assertArrayEquals(keyPair.getPublic().getEncoded(), kex.generateKey(rawKey, false).getEncoded());

		kex = MLKEMKeyExchange.ML_KEM_1024;
		keyPair = kex.generateKeyPair(RANDOM);
		rawKey = kex.getRawKey(keyPair.getPublic());
		assertArrayEquals(keyPair.getPublic().getEncoded(), kex.generateKey(rawKey, false).getEncoded());
	}
	
	@Test
	public void testGenerateKeyWithCiphertext() throws Exception {
		MLKEMKeyExchange kex = MLKEMKeyExchange.ML_KEM_512;
		PublicKey key = kex.generateKey(new byte[768], true);
		assertNull(key.getFormat());
		assertEquals("ML-KEM", key.getAlgorithm());
		assertArrayEquals(new byte[768], key.getEncoded());

		kex = MLKEMKeyExchange.ML_KEM_768;
		key = kex.generateKey(new byte[1088], true);
		assertNull(key.getFormat());
		assertEquals("ML-KEM", key.getAlgorithm());
		assertArrayEquals(new byte[1088], key.getEncoded());

		kex = MLKEMKeyExchange.ML_KEM_1024;
		key = kex.generateKey(new byte[1568], true);
		assertNull(key.getFormat());
		assertEquals("ML-KEM", key.getAlgorithm());
		assertArrayEquals(new byte[1568], key.getEncoded());
		
		assertEquals("Invalid data length for ML-KEM ciphertext", 
				assertThrows(InvalidKeySpecException.class, 
						() -> MLKEMKeyExchange.ML_KEM_1024.generateKey(new byte[1569], true)).getMessage());
		assertEquals("Invalid data length for ML-KEM ciphertext", 
				assertThrows(InvalidKeySpecException.class, 
						() -> MLKEMKeyExchange.ML_KEM_1024.generateKey(new byte[1567], true)).getMessage());
	}
	
	@Test
	public void testGetRawKey() {
		assertEquals(23, MLKEMKeyExchange.ML_KEM_512.getRawKey(new TestPublicKey("ALGO", new byte[23])).length);
		assertEquals(23, MLKEMKeyExchange.ML_KEM_768.getRawKey(new TestPublicKey("ALGO", new byte[23])).length);
		assertEquals(23, MLKEMKeyExchange.ML_KEM_1024.getRawKey(new TestPublicKey("ALGO", new byte[23])).length);
		assertEquals(1, MLKEMKeyExchange.ML_KEM_512.getRawKey(new TestPublicKey("ALGO", "FORMAT", new byte[23])).length);
		assertEquals(1, MLKEMKeyExchange.ML_KEM_768.getRawKey(new TestPublicKey("ALGO", "FORMAT", new byte[23])).length);
		assertEquals(1, MLKEMKeyExchange.ML_KEM_1024.getRawKey(new TestPublicKey("ALGO", "FORMAT", new byte[23])).length);
	}
	
	@Test
	public void testMockedGenerateKeyPair() throws Exception {
		MLKEM kem = new MLKEM(MLKEM.ALGORITHM, MLKEMTest.NamedParameterSpec.class.getName(), MLKEMTest.KEM.class.getName()) {
			@Override
			KeyPair generateKeyPair(String algorithm, SecureRandom random) {
				return new KeyPair(new TestPublicKey(algorithm, random), null);
			}
		};
		MLKEMKeyExchange kex = new MLKEMKeyExchange("ALGO1", new byte[0], 1, 1, kem);
		KeyPair keyPair = kex.generateKeyPair(RANDOM);
		TestPublicKey publicKey = (TestPublicKey) keyPair.getPublic();
		assertEquals("ALGO1", publicKey.getAlgorithm());
		assertSame(RANDOM, publicKey.value);
		
		kem = new MLKEM(MLKEM.ALGORITHM, MLKEMTest.NamedParameterSpec.class.getName(), MLKEMTest.KEM.class.getName()) {
			@Override
			byte[][] generateSecret(PublicKey publicKey, SecureRandom random) {
				return new byte[][] {publicKey.getEncoded(), new byte[100]};
			}
		};
		kex = new MLKEMKeyExchange("ALGO1", new byte[0], 1, 1, kem);
		keyPair = kex.generateKeyPair(new TestPublicKey("ALGO2", new byte[32]), RANDOM);
		assertEquals(32, keyPair.getPrivate().getEncoded().length);
		assertEquals(100, keyPair.getPublic().getEncoded().length);
	}
		
	@Test
	public void testMockedGenerateSecret() throws Exception {
		MLKEM kem = new MLKEM(MLKEM.ALGORITHM, MLKEMTest.NamedParameterSpec.class.getName(), MLKEMTest.KEM.class.getName()) {
			@Override
			byte[][] generateSecret(PublicKey publicKey, SecureRandom random) {
				return new byte[][] {publicKey.getEncoded(), new byte[100]};
			}

			@Override
			byte[] generateSecret(PrivateKey privateKey, byte[] ciphertext) {
				return new byte[privateKey.getEncoded().length + ciphertext.length];
			}
		};
		MLKEMKeyExchange kex = new MLKEMKeyExchange("ALGO1", new byte[0], 1, 1, kem);
		KeyPair keyPair = kex.generateKeyPair(new TestPublicKey("ALGO2", new byte[32]), RANDOM);
		
		assertEquals(32, kex.generateSecret(keyPair.getPrivate(), null, RANDOM).length);
		assertEquals(109, kex.generateSecret(new TestPrivateKey("ALGO3", new byte[9]), keyPair.getPublic(), RANDOM).length);
		
	}

	@Test
	public void testMockedGenerateKey() throws Exception {
		MLKEM kem = new MLKEM(MLKEM.ALGORITHM, MLKEMTest.NamedParameterSpec.class.getName(), MLKEMTest.KEM.class.getName()) {
			@Override
			KeyFactory getKeyFactory() throws NoSuchAlgorithmException {
				return KeyFactory.getInstance("RSA");
			}
		};
		MLKEMKeyExchange kex = new MLKEMKeyExchange("ALGO1", new byte[0], 1, 1, kem);
		KeyPairGenerator keyGenerator = KeyPairGenerator.getInstance("RSA");
		keyGenerator.initialize(new RSAKeyGenParameterSpec(1024, RSAKeyGenParameterSpec.F0), RANDOM);
		KeyPair keyPair = keyGenerator.generateKeyPair();
		byte[] encoded = keyPair.getPublic().getEncoded();
		assertNotNull(kex.generateKey(encoded, false));
	}
	
	static class TestPrivateKey implements PrivateKey {

		private static final long serialVersionUID = 1L;

		String algorithm;

		Object value;

		TestPrivateKey(String algorithm, Object value) {
			this.algorithm = algorithm;
			this.value = value;
		}

		@Override
		public String getAlgorithm() {
			return algorithm;
		}

		@Override
		public String getFormat() {
			return null;
		}

		@Override
		public byte[] getEncoded() {
			if (value instanceof byte[]) {
				return (byte[]) value;
			}
			return null;
		}
	}
	
	static class TestPublicKey implements PublicKey {

		private static final long serialVersionUID = 1L;

		String algorithm;

		String format;
		
		Object value;
		
		TestPublicKey(String algorithm, Object value) {
			this.algorithm = algorithm;
			this.value = value;
		}

		TestPublicKey(String algorithm, String format, Object value) {
			this.algorithm = algorithm;
			this.format = format;
			this.value = value;
		}
		
		@Override
		public String getAlgorithm() {
			return algorithm;
		}

		@Override
		public String getFormat() {
			return format;
		}

		@Override
		public byte[] getEncoded() {
			if (value instanceof byte[]) {
				return (byte[]) value;
			}
			return null;
		}
	}
}
