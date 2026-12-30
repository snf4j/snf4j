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

import java.nio.ByteBuffer;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.spec.InvalidKeySpecException;

import org.snf4j.core.ByteBufferArray;
import org.snf4j.tls.alert.Alert;
import org.snf4j.tls.crypto.IKeyExchange;
import org.snf4j.tls.crypto.IMLKEMKeyExchange;
import org.snf4j.tls.crypto.MLKEMKeyExchange;

public class MLKEMNamedGroupSpec extends AbstractNamedGroupSpec {

	public final static MLKEMNamedGroupSpec MLKEM512 = new MLKEMNamedGroupSpec(MLKEMKeyExchange.ML_KEM_512);

	public final static MLKEMNamedGroupSpec MLKEM768 = new MLKEMNamedGroupSpec(MLKEMKeyExchange.ML_KEM_768);

	public final static MLKEMNamedGroupSpec MLKEM1024 = new MLKEMNamedGroupSpec(MLKEMKeyExchange.ML_KEM_1024);
	
	private final IMLKEMKeyExchange keyExchange;
	
	public MLKEMNamedGroupSpec(IMLKEMKeyExchange keyExchange) {
		super();
		this.keyExchange = keyExchange;
	}

	@Override
	public boolean isImplemented() {
		return keyExchange.isImplemented();
	}

	@Override
	public ParsedKey parse(ByteBufferArray srcs, int remaining, boolean client) throws Alert {
		int length = getDataLength(client);
		
		if (remaining != length) {
			throw decodeError("MLKEM key exchange unexpected size");
		}
		
		byte[] data = new byte[length];
		
		srcs.get(data);
		return new MLKEMParsedKey(data, client);
	}

	@Override
	public int getDataLength(boolean client) {
		return client ? keyExchange.getKeyLength() : keyExchange.getCiphertextLength();
	}

	@Override
	public void getData(ByteBuffer buffer, PublicKey key) {
		buffer.put(keyExchange.getRawKey(key));
	}

	@Override
	public void getData(ByteBuffer buffer, ParsedKey key) {
		buffer.put(((MLKEMParsedKey)key).getData());
	}

	@Override
	public IKeyExchange getKeyExchange() {
		return keyExchange;
	}

	@Override
	public PublicKey generateKey(ParsedKey key) throws Alert {
		MLKEMParsedKey parsedKey = (MLKEMParsedKey) key;
		
		try {
			return keyExchange.generateKey(parsedKey.getData(), !parsedKey.isClient());
		} catch (NoSuchAlgorithmException e) {
			throw internalError("No ML-KEM algorithm", e);
		} catch (InvalidKeySpecException e) {
			throw internalError("Invalid ML-KEM key specification", e);			
		} catch (Exception e) {
			throw internalError("ML-KEM key generation failure", e);
		}
	}

	private class MLKEMParsedKey implements ParsedKey {
		
		private final byte[] data;

		private final boolean client;

		MLKEMParsedKey(byte[] data, boolean client) {
			super();
			this.client = client;
			this.data = data;
		}

		boolean isClient() {
			return client;
		}

		byte[] getData() {
			return data;
		}
	}
}
