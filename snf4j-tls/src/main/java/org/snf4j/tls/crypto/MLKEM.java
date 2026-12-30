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

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;

import javax.crypto.SecretKey;

class MLKEM {

	final static String ALGORITHM = "ML-KEM";

	private final static String SECRET_KEY_ALGORITHM = "AES";

	private final static int SECRET_KEY_LENGTH = 32;
	
	private final static String PARAMETER_SPEC_NAME = "java.security.spec.NamedParameterSpec";
	
	private final static String KEM_NAME = "javax.crypto.KEM";
	
	private final String algorithm;
	
	private final Constructor<?> parameterSpec;

	private final Object kem;
	
	private final Method newEncapsulator;
	
	private final Method newDecapsulator;
	
	private volatile Method decapsulate;
	
	private volatile Method encapsulate;
	
	private volatile Method key;
	
	private volatile Method encapsulation;
	
	final static MLKEM DEFAULT = new MLKEM();
	
	private MLKEM() {
		this(ALGORITHM, PARAMETER_SPEC_NAME, KEM_NAME);
	}
	
	MLKEM(String algorithm, String parameterSpecName, String kemName) {
		this.algorithm = algorithm;
		
		Constructor<?> parameterSpec = null;
		Object kem = null;
		Method newEncapsulator = null;
		Method newDecapsulator = null;
		
		try {
			Class.forName(parameterSpecName).getDeclaredField("ML_KEM_512");
			parameterSpec = Class.forName(parameterSpecName).getConstructor(String.class);
			kem = Class.forName(kemName).getDeclaredMethod("getInstance", String.class).invoke(null, this.algorithm);
			newEncapsulator = kem.getClass().getDeclaredMethod("newEncapsulator", PublicKey.class, SecureRandom.class);
			newDecapsulator = kem.getClass().getDeclaredMethod("newDecapsulator", PrivateKey.class);

		} catch (Exception e) {
		}
		this.parameterSpec = parameterSpec;
		this.kem = kem;
		this.newEncapsulator = newEncapsulator;
		this.newDecapsulator = newDecapsulator;
	}

	boolean isImplemented() {
		return parameterSpec != null;
	}
	
	AlgorithmParameterSpec newParameterSpec(String algorithm) throws NoSuchAlgorithmException {
		try {
			return (AlgorithmParameterSpec) parameterSpec.newInstance(algorithm);
		} catch (Exception e) {
			throw new NoSuchAlgorithmException();
		}
	}
	
	KeyPair generateKeyPair(String algorithm, SecureRandom random) throws NoSuchAlgorithmException, InvalidAlgorithmParameterException {
		KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(algorithm);
		keyPairGenerator.initialize(newParameterSpec(algorithm), random);
		return keyPairGenerator.genKeyPair();
	}
	
	byte[] generateSecret(PrivateKey privateKey, byte[] ciphertext) throws NoSuchAlgorithmException, InvalidKeyException {
		try {
			Object decapsulator = newDecapsulator.invoke(kem, privateKey);
			
			if (decapsulate == null) {
				decapsulate = decapsulator.getClass().getDeclaredMethod("decapsulate", 
						byte[].class, 
						int.class, 
						int.class, 
						String.class);
			}
			
			try {
				return ((SecretKey) decapsulate.invoke(decapsulator, 
						ciphertext, 
						0, 
						SECRET_KEY_LENGTH, 
						SECRET_KEY_ALGORITHM)).getEncoded();
			}
			catch (Exception e) {
				throw new InvalidKeyException("Invalid ML-KEM ciphertext", e);
			}
		} catch (InvalidKeyException e) {
			throw e;
		}
		catch (Exception e) {
			throw new NoSuchAlgorithmException();
		}
	}

	byte[][] generateSecret(PublicKey publicKey, SecureRandom random)  throws NoSuchAlgorithmException, InvalidKeyException {
		try {
			Object encapsulator = newEncapsulator.invoke(kem, publicKey, random);
			Object encapsulated; 
			
			if (encapsulation == null) {
				encapsulate = encapsulator.getClass().getDeclaredMethod("encapsulate", 
						int.class, 
						int.class, 
						String.class);
				encapsulated = encapsulate.invoke(encapsulator, 
						0, 
						SECRET_KEY_LENGTH, 
						SECRET_KEY_ALGORITHM);
				key = encapsulated.getClass().getDeclaredMethod("key");
				encapsulation = encapsulated.getClass().getDeclaredMethod("encapsulation");
			}
			else {
				encapsulated = encapsulate.invoke(encapsulator, 
						0, 
						SECRET_KEY_LENGTH, 
						SECRET_KEY_ALGORITHM);
			}
			
			return new byte[][] {
				((SecretKey) key.invoke(encapsulated)).getEncoded(), 
				(byte[]) encapsulation.invoke(encapsulated)
				}; 
		} catch (Exception e) {
			if (e.getCause() instanceof InvalidKeyException) {
				throw (InvalidKeyException)e.getCause();
			}
			throw new NoSuchAlgorithmException();
		}
	}
	
	KeyFactory getKeyFactory() throws NoSuchAlgorithmException {
		return KeyFactory.getInstance(algorithm);
	}
}
