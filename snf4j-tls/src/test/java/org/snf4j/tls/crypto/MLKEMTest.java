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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.security.InvalidKeyException;
import java.security.KeyPair;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.RSAKeyGenParameterSpec;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.Assume;
import org.junit.Test;
import org.snf4j.tls.CommonTest;

public class MLKEMTest extends CommonTest {
	
	static Exception decapsulateException = null;

	static Exception encapsulateException = null;
	
	static Object decapsulator = null;
	
	@Test
	public void testIsImplemented() {
		assertEquals(JAVA24, MLKEM.DEFAULT.isImplemented());
		
		assertTrue(new MLKEM("ML-KEM", 
				NamedParameterSpec.class.getName(), 
				KEM.class.getName()).isImplemented());
		assertFalse(new MLKEM("ML-KEM", 
				NotImplementedNamedParameterSpec.class.getName(), 
				KEM.class.getName()).isImplemented());
	}
	
	@Test
	public void testGenerateSecret() throws Exception {
		Assume.assumeTrue(JAVA24);

		MLKEM mlkem = MLKEM.DEFAULT;
		KeyPair keyPair = mlkem.generateKeyPair("ML-KEM-512", RANDOM);
		byte[][] secrets = mlkem.generateSecret(keyPair.getPublic(), RANDOM);
		byte[] secret = mlkem.generateSecret(keyPair.getPrivate(), secrets[1]);
		assertArrayEquals(secret, secrets[0]);

		keyPair = mlkem.generateKeyPair("ML-KEM-768", RANDOM);
		secrets = mlkem.generateSecret(keyPair.getPublic(), RANDOM);
		secret = mlkem.generateSecret(keyPair.getPrivate(), secrets[1]);
		assertArrayEquals(secret, secrets[0]);

		keyPair = mlkem.generateKeyPair("ML-KEM-1024", RANDOM);
		secrets = mlkem.generateSecret(keyPair.getPublic(), RANDOM);
		secret = mlkem.generateSecret(keyPair.getPrivate(), secrets[1]);
		assertArrayEquals(secret, secrets[0]);
	}

	@Test
	public void testNewParameterSpec() throws Exception {
		MLKEM kem = new MLKEM("ML-KEM", NamedParameterSpec.class.getName(), KEM.class.getName());
	
		assertNotNull(kem.newParameterSpec("ML-KEM-1024"));
		assertThrows(NoSuchAlgorithmException.class, () -> kem.newParameterSpec("X"));
	}
	
	@Test
	public void testGenerateSecretWithPrivateKey() throws Exception {
		MLKEM kem = new MLKEM("ML-KEM", NamedParameterSpec.class.getName(), KEM.class.getName());
	
		decapsulateException = null;
		decapsulator = new Decapsulator();
		assertNotNull(kem.generateSecret(null, new byte[10]));
		decapsulateException = new InvalidKeyException();
		assertThrows(InvalidKeyException.class, () -> kem.generateSecret(null, new byte[10]));
		decapsulateException = null;
		decapsulator = new Object();
		MLKEM kem2 = new MLKEM("ML-KEM", NamedParameterSpec.class.getName(), KEM.class.getName());
		assertThrows(NoSuchAlgorithmException.class, () -> kem2.generateSecret(null, new byte[10]));
	}

	@Test
	public void testGenerateSecretWithPublicKey() throws Exception {
		MLKEM kem = new MLKEM("ML-KEM", NamedParameterSpec.class.getName(), KEM.class.getName());
		
		encapsulateException = null;
		byte[][] secrets = kem.generateSecret(null, RANDOM);
		assertNotNull(secrets[0]);
		assertNotNull(secrets[1]);
		secrets = kem.generateSecret(null, RANDOM);
		assertNotNull(secrets[0]);
		assertNotNull(secrets[1]);
		encapsulateException = new InvalidKeyException();
		assertThrows(InvalidKeyException.class, () -> kem.generateSecret(null, RANDOM));
		encapsulateException = new Exception();
		assertThrows(NoSuchAlgorithmException.class, () -> kem.generateSecret(null, RANDOM));
	}
	
	@Test
	public void testGetKeyFactory() throws Exception {
		MLKEM kem = new MLKEM("RSA", NamedParameterSpec.class.getName(), KEM.class.getName());
		assertEquals("RSA", kem.getKeyFactory().getAlgorithm());
	}
	
	@Test
	public void testGenerateKeyPair() throws Exception {
		MLKEM kem = new MLKEM("RSA", NamedParameterSpec.class.getName(), KEM.class.getName()) {
			AlgorithmParameterSpec newParameterSpec(String algorithm) throws NoSuchAlgorithmException {
				return new RSAKeyGenParameterSpec(2024, RSAKeyGenParameterSpec.F0);
			}
		};
		kem.generateKeyPair("RSA", RANDOM);
	}
	
	public static class NamedParameterSpec implements AlgorithmParameterSpec {
		Object ML_KEM_512 = null;
		
		public NamedParameterSpec(String algorithm) {
			if (!algorithm.startsWith("ML-KEM-")) {
				throw new IllegalArgumentException();
			}
		}
	}

	public static class NotImplementedNamedParameterSpec {
		public NotImplementedNamedParameterSpec(String algorithm) {}
	}
	
	public static class KEM {
		
		private KEM(String algorithm) {
		}
		
		public static KEM getInstance(String algorithm) {
			return new KEM(algorithm); 
		}
		
		public Object newEncapsulator(PublicKey key, SecureRandom random) {
			return new Encapsulator();
		}
		
		public Object newDecapsulator(PrivateKey key) {
			return decapsulator;
		}
	}

	
	public static class Decapsulator {
		public SecretKey decapsulate(byte[] ciphertext, int from, int to, String algorithm) throws Exception {
			if (decapsulateException != null) {
				throw decapsulateException;
			}
			return new SecretKeySpec(new byte[32], "AES");
		}
	}
	
	public static class Encapsulator {
		public Object encapsulate(int from, int to, String algorithm) throws Exception {
			if (encapsulateException != null) {
				throw encapsulateException;
			}
			return new Encapsulated();
		}
	}
	
	public static class Encapsulated {
		public SecretKey key() throws Exception {
			return new SecretKeySpec(new byte[32], "AES");
		}
		
		public byte[] encapsulation() throws Exception {
			return new byte[10];
		}
	}
}
