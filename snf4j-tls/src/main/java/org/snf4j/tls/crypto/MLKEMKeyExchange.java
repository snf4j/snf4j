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

import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

public class MLKEMKeyExchange implements IMLKEMKeyExchange {

	public final static MLKEMKeyExchange ML_KEM_512 = new MLKEMKeyExchange(
			"ML-KEM-512",
			new byte[] {48, -126, 3, 50, 48, 11, 6, 9, 96, -122, 72, 1, 101, 3, 4, 4, 1, 3, -126, 3, 33, 0},
			800,
			768,
			MLKEM.DEFAULT
	);

	public final static MLKEMKeyExchange ML_KEM_768 = new MLKEMKeyExchange(
			"ML-KEM-768",
			new byte[] {48, -126, 4, -78, 48, 11, 6, 9, 96, -122, 72, 1, 101, 3, 4, 4, 2, 3, -126, 4, -95, 0},
			1184,
			1088,
			MLKEM.DEFAULT
	);

	public final static MLKEMKeyExchange ML_KEM_1024 = new MLKEMKeyExchange(
			"ML-KEM-1024",
			new byte[] {48, -126, 6, 50, 48, 11, 6, 9, 96, -122, 72, 1, 101, 3, 4, 4, 3, 3, -126, 6, 33, 0},
			1568,
			1568,
			MLKEM.DEFAULT
	);

	private final String algorithm;
	
	private final byte[] asn1Prefix;
	
	private final int keyLength;

	private final int ciphertextLength;
	
	private final MLKEM mlkem;
	
	public MLKEMKeyExchange(String algorithm, byte[] asn1Prefix, int keyLength, int ciphertextLength, MLKEM mlkem) {
		super();
		this.algorithm = algorithm;
		this.asn1Prefix = asn1Prefix;
		this.keyLength = keyLength;
		this.ciphertextLength = ciphertextLength;
		this.mlkem = mlkem;
	}

	@Override
	public String getAlgorithm() {
		return algorithm;
	}

	@Override
	public boolean isImplemented() {
		return mlkem.isImplemented();
	}

	@Override
	public byte[] generateSecret(PrivateKey privateKey, PublicKey publicKey, SecureRandom random) throws NoSuchAlgorithmException, GeneralSecurityException {
		if (privateKey instanceof Secret) {
			return ((Secret)privateKey).getEncoded();
		}
		return mlkem.generateSecret(privateKey, ((Ciphertext)publicKey).getEncoded());
	}

	@Override
	public KeyPair generateKeyPair(SecureRandom random)	throws NoSuchAlgorithmException, GeneralSecurityException {
		return mlkem.generateKeyPair(algorithm, random);
	}

	@Override
	public KeyPair generateKeyPair(PublicKey publicKey, SecureRandom random) throws NoSuchAlgorithmException, GeneralSecurityException {
		byte[][] secrets = mlkem.generateSecret(publicKey, random);
		return new KeyPair(new Ciphertext(secrets[1]), new Secret(secrets[0]));
	}
	
	@Override
	public byte[] getRawKey(PublicKey key) {
		byte[] encodedKey = key.getEncoded();
		
		if (key.getFormat() == null) {
			return encodedKey;
		}
		return Arrays.copyOfRange(encodedKey, asn1Prefix.length, encodedKey.length);
	}
	
	@Override
	public PublicKey generateKey(byte[] rawKey, boolean ciphertext) throws NoSuchAlgorithmException, InvalidKeySpecException {
		if (ciphertext) {
			if (rawKey.length != ciphertextLength) {
				throw new InvalidKeySpecException("Invalid data length for ML-KEM ciphertext");
			}
			return new Ciphertext(rawKey);
		}
		
		byte[] encodedKey = Arrays.copyOf(asn1Prefix, asn1Prefix.length + rawKey.length);

		System.arraycopy(rawKey, 0, encodedKey, asn1Prefix.length, rawKey.length);
		return mlkem.getKeyFactory().generatePublic(new X509EncodedKeySpec(encodedKey));
	}

	@Override
	public int getKeyLength() {
		return keyLength;
	}
	
	@Override
	public int getCiphertextLength() {
		return ciphertextLength;
	}
	
	private static class BaseKey {

		public String getAlgorithm() {
			return MLKEM.ALGORITHM;
		}


		public String getFormat() {
			return null;
		}
	}
	
	private static class Ciphertext extends BaseKey implements PublicKey {

		private static final long serialVersionUID = 1L;

		private final byte[] ciphertext;
		
		public Ciphertext(byte[] ciphertext) {
			super();
			this.ciphertext = ciphertext;
		}

		@Override
		public byte[] getEncoded() {
			return ciphertext;
		}	
	}
	
	private static class Secret extends BaseKey implements PrivateKey {

		private static final long serialVersionUID = 1L;

		private final byte[] secret;
		
		public Secret(byte[] secret) {
			this.secret = secret;
		}

		@Override
		public byte[] getEncoded() {
			return secret;
		}
	}

}
