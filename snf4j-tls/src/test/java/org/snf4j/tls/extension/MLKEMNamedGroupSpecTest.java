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
package org.snf4j.tls.extension;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.KeyException;
import java.security.KeyPair;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;

import org.junit.Assume;
import org.junit.Test;
import org.snf4j.core.ByteBufferArray;
import org.snf4j.tls.alert.Alert;
import org.snf4j.tls.alert.DecodeErrorAlert;
import org.snf4j.tls.alert.InternalErrorAlert;
import org.snf4j.tls.crypto.IKeyExchange;
import org.snf4j.tls.crypto.IMLKEMKeyExchange;
import org.snf4j.tls.crypto.MLKEMKeyExchange;

public class MLKEMNamedGroupSpecTest extends ExtensionTest {

	static GeneralSecurityException generateKeyException;
	
	@Test
	public void testIsImplemented() {
		assertEquals(JAVA24, MLKEMNamedGroupSpec.MLKEM512.isImplemented());
		assertEquals(JAVA24, MLKEMNamedGroupSpec.MLKEM768.isImplemented());
		assertEquals(JAVA24, MLKEMNamedGroupSpec.MLKEM1024.isImplemented());
	}
	
	@Test
	public void testGetDataLength() {
		assertEquals(800, MLKEMNamedGroupSpec.MLKEM512.getDataLength(true));
		assertEquals(768, MLKEMNamedGroupSpec.MLKEM512.getDataLength(false));
		assertEquals(1184, MLKEMNamedGroupSpec.MLKEM768.getDataLength(true));
		assertEquals(1088, MLKEMNamedGroupSpec.MLKEM768.getDataLength(false));
		assertEquals(1568, MLKEMNamedGroupSpec.MLKEM1024.getDataLength(true));
		assertEquals(1568, MLKEMNamedGroupSpec.MLKEM1024.getDataLength(false));
	}
	
	@Test
	public void testgetKeyExchange() {
		assertSame(MLKEMKeyExchange.ML_KEM_512, MLKEMNamedGroupSpec.MLKEM512.getKeyExchange());
		assertSame(MLKEMKeyExchange.ML_KEM_768, MLKEMNamedGroupSpec.MLKEM768.getKeyExchange());
		assertSame(MLKEMKeyExchange.ML_KEM_1024, MLKEMNamedGroupSpec.MLKEM1024.getKeyExchange());	
	}
	
	@Test
	public void test() throws Exception {
		Assume.assumeTrue(JAVA24);
		
		MLKEMNamedGroupSpec spec1 = MLKEMNamedGroupSpec.MLKEM512;
		IKeyExchange kex = spec1.getKeyExchange();
		KeyPair cliKeyPair = kex.generateKeyPair(RANDOM);
		ByteBuffer buf = ByteBuffer.allocate(4000);
		ByteBuffer buf2 = ByteBuffer.allocate(4000);
		spec1.getData(buf, cliKeyPair.getPublic());
		buf.flip();
		assertEquals(800, buf.remaining());
		ParsedKey parsedKey = spec1.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining(), true);
		buf2.clear();
		spec1.getData(buf2, parsedKey);
		buf2.flip();
		assertEquals(800, buf2.remaining());
		assertThrows(Alert.class, () -> spec1.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining()+1, true));
		assertThrows(Alert.class, () -> spec1.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining()-1, true));
		PublicKey publicKey = spec1.generateKey(parsedKey);
		KeyPair srvKeyPair = kex.generateKeyPair(publicKey, RANDOM);
		byte[] secret1 = kex.generateSecret(srvKeyPair.getPrivate(), publicKey, RANDOM);
		buf.clear();
		spec1.getData(buf, srvKeyPair.getPublic());
		buf.flip();
		assertEquals(768, buf.remaining());
		parsedKey = spec1.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining(), false);
		byte[] secret2 = kex.generateSecret(cliKeyPair.getPrivate(), spec1.generateKey(parsedKey), RANDOM);
		assertArrayEquals(secret1, secret2);

		MLKEMNamedGroupSpec spec2 = MLKEMNamedGroupSpec.MLKEM768;
		kex = spec2.getKeyExchange();
		cliKeyPair = kex.generateKeyPair(RANDOM);
		buf.clear();
		spec2.getData(buf, cliKeyPair.getPublic());
		buf.flip();
		assertEquals(1184, buf.remaining());
		parsedKey = spec2.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining(), true);
		buf2.clear();
		spec2.getData(buf2, parsedKey);
		buf2.flip();
		assertEquals(1184, buf2.remaining());
		assertThrows(Alert.class, () -> spec2.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining()+1, true));
		assertThrows(Alert.class, () -> spec2.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining()-1, true));
		publicKey = spec2.generateKey(parsedKey);
		srvKeyPair = kex.generateKeyPair(publicKey, RANDOM);
		secret1 = kex.generateSecret(srvKeyPair.getPrivate(), publicKey, RANDOM);
		buf.clear();
		spec2.getData(buf, srvKeyPair.getPublic());
		buf.flip();
		assertEquals(1088, buf.remaining());
		parsedKey = spec2.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining(), false);
		secret2 = kex.generateSecret(cliKeyPair.getPrivate(), spec2.generateKey(parsedKey), RANDOM);
		assertArrayEquals(secret1, secret2);

		MLKEMNamedGroupSpec spec3 = MLKEMNamedGroupSpec.MLKEM1024;
		kex = spec3.getKeyExchange();
		cliKeyPair = kex.generateKeyPair(RANDOM);
		buf.clear();
		spec3.getData(buf, cliKeyPair.getPublic());
		buf.flip();
		assertEquals(1568, buf.remaining());
		parsedKey = spec3.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining(), true);
		buf2.clear();
		spec3.getData(buf2, parsedKey);
		buf2.flip();
		assertEquals(1568, buf2.remaining());
		assertEquals("Extension 'key_share' parsing failure: MLKEM key exchange unexpected size", 
				assertThrows(DecodeErrorAlert.class, () -> spec3.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining()+1, true)).getMessage());
		assertThrows(DecodeErrorAlert.class, () -> spec3.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining()-1, true));
		publicKey = spec3.generateKey(parsedKey);
		srvKeyPair = kex.generateKeyPair(publicKey, RANDOM);
		secret1 = kex.generateSecret(srvKeyPair.getPrivate(), publicKey, RANDOM);
		buf.clear();
		spec3.getData(buf, srvKeyPair.getPublic());
		buf.flip();
		assertEquals(1568, buf.remaining());
		parsedKey = spec3.parse(ByteBufferArray.wrap(new ByteBuffer[] {buf}), buf.remaining(), false);
		secret2 = kex.generateSecret(cliKeyPair.getPrivate(), spec3.generateKey(parsedKey), RANDOM);
		assertArrayEquals(secret1, secret2);		
	}
	
	@Test
	public void testParse() throws Exception {
		MLKEMNamedGroupSpec spec1 = MLKEMNamedGroupSpec.MLKEM512;
		byte[] bytes = bytes(800, (byte)1, (byte)2, (byte)3);
		ParsedKey key = spec1.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes)}), 800, true);
		byte[] bytes2 = new byte[800];
		spec1.getData(ByteBuffer.wrap(bytes2), key);
		assertArrayEquals(bytes, bytes2);

		MLKEMNamedGroupSpec spec2 = MLKEMNamedGroupSpec.MLKEM768;
		bytes = bytes(1184, (byte)1, (byte)2, (byte)3);
		key = spec2.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes)}), 1184, true);
		bytes2 = new byte[1184];
		spec2.getData(ByteBuffer.wrap(bytes2), key);
		assertArrayEquals(bytes, bytes2);

		MLKEMNamedGroupSpec spec3 = MLKEMNamedGroupSpec.MLKEM1024;
		bytes = bytes(1568, (byte)1, (byte)2, (byte)3);
		key = spec3.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes)}), 1568, true);
		bytes2 = new byte[1568];
		spec3.getData(ByteBuffer.wrap(bytes2), key);
		assertArrayEquals(bytes, bytes2);

		byte[] bytes3 = bytes(800, (byte)1, (byte)2, (byte)3);
		assertThrows(DecodeErrorAlert.class, () -> spec1.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes3)}), 800+1, true));
		assertThrows(DecodeErrorAlert.class, () -> spec1.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes3)}), 800-1, true));
		byte[] bytes4 = bytes(1184, (byte)1, (byte)2, (byte)3);
		assertThrows(DecodeErrorAlert.class, () -> spec2.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes4)}), 1184+1, true));
		assertThrows(DecodeErrorAlert.class, () -> spec2.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes4)}), 1184-1, true));
		byte[] bytes5 = bytes(1568, (byte)1, (byte)2, (byte)3);
		assertThrows(DecodeErrorAlert.class, () -> spec3.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes5)}), 1568+1, true));
		assertThrows(DecodeErrorAlert.class, () -> spec3.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes5)}), 1568-1, true));
	}
	
	@Test
	public void testGetData() {
		MLKEMNamedGroupSpec spec1 = MLKEMNamedGroupSpec.MLKEM512;
		TestPublicKey key = new TestPublicKey(bytes(800, (byte)1, (byte)2, (byte)3));
		spec1.getData(buffer, key);
		buffer.flip();
		assertEquals(800, buffer.remaining());
		byte[] bytes = new byte[800];
		buffer.get(bytes);
		assertArrayEquals(key.encoded, bytes);
		key.format = "FORMAT";
		buffer.clear();
		spec1.getData(buffer, key);
		buffer.flip();
		assertEquals(800-22, buffer.remaining());
	}
	
	@Test
	public void testGenerateKey() throws Exception {
		MLKEMNamedGroupSpec spec = new MLKEMNamedGroupSpec(new TestMLKEMKeyExchange());
		byte[] bytes = bytes(800, (byte)1, (byte)2, (byte)3);
		ParsedKey parsedKey1 = MLKEMNamedGroupSpec.MLKEM512.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes)}), 800, true);
		generateKeyException = null;
		PublicKey key = spec.generateKey(parsedKey1);
		assertEquals("", key.getFormat());
		assertArrayEquals(bytes, key.getEncoded());

		bytes = bytes(768, (byte)1, (byte)2, (byte)3);
		ParsedKey parsedKey2 = MLKEMNamedGroupSpec.MLKEM512.parse(ByteBufferArray.wrap(new ByteBuffer[] {ByteBuffer.wrap(bytes)}), 768, false);
		key = spec.generateKey(parsedKey2);
		assertEquals("CIPHERTEXT", key.getFormat());
		assertArrayEquals(bytes, key.getEncoded());
		
		generateKeyException = new NoSuchAlgorithmException("X");
		assertEquals("Extension 'key_share' internal failure: No ML-KEM algorithm", 
				assertThrows(InternalErrorAlert.class, () -> spec.generateKey(parsedKey2)).getMessage());
		generateKeyException = new InvalidKeySpecException("X");
		assertEquals("Extension 'key_share' internal failure: Invalid ML-KEM key specification", 
				assertThrows(InternalErrorAlert.class, () -> spec.generateKey(parsedKey2)).getMessage());
		generateKeyException = new KeyException("X");
		assertEquals("Extension 'key_share' internal failure: ML-KEM key generation failure", 
				assertThrows(InternalErrorAlert.class, () -> spec.generateKey(parsedKey2)).getMessage());
	}
	
	static class TestPublicKey implements PublicKey {

		private static final long serialVersionUID = 1L;

		byte[] encoded;
		
		String format;
		
		TestPublicKey(byte[] encoded) {
			this.encoded = encoded;
		}

		TestPublicKey(String format, byte[] encoded) {
			this.format = format;
			this.encoded = encoded;
		}
		
		@Override
		public String getAlgorithm() {
			return "ML-KEM";
		}

		@Override
		public String getFormat() {
			return format;
		}

		@Override
		public byte[] getEncoded() {
			return encoded;
		}
	}
	
	static class TestMLKEMKeyExchange implements IMLKEMKeyExchange {

		@Override
		public String getAlgorithm() {
			return null;
		}

		@Override
		public boolean isImplemented() {
			return false;
		}

		@Override
		public byte[] generateSecret(PrivateKey privateKey, PublicKey publicKey, SecureRandom random)
				throws NoSuchAlgorithmException, GeneralSecurityException {
			return null;
		}

		@Override
		public KeyPair generateKeyPair(SecureRandom random)
				throws NoSuchAlgorithmException, GeneralSecurityException {
			return null;
		}

		@Override
		public byte[] getRawKey(PublicKey key) {
			return null;
		}

		@Override
		public PublicKey generateKey(byte[] rawKey, boolean ciphertext)
				throws NoSuchAlgorithmException, InvalidKeySpecException {
			if (generateKeyException != null) {
				if (generateKeyException instanceof NoSuchAlgorithmException) {
					throw (NoSuchAlgorithmException)generateKeyException;
				}
				else if (generateKeyException instanceof InvalidKeySpecException) {
					throw (InvalidKeySpecException)generateKeyException;
				}
				throw new NullPointerException();
			}
			return new TestPublicKey(ciphertext ? "CIPHERTEXT" : "", rawKey);
		}

		@Override
		public int getKeyLength() {
			return 0;
		}

		@Override
		public int getCiphertextLength() {
			return 0;
		}
		
	};

}
