package com.nort8985.buildvision.schematic.parser;

/**
 * Decodes the LEB128 varint block data used by Sponge schematics and WorldEdit's palette
 * {@code .schematic} variant.
 */
final class VarIntReader {
	private final byte[] data;
	private int position;

	VarIntReader(byte[] data) {
		this.data = data;
	}

	boolean hasNext() {
		return this.position < this.data.length;
	}

	int position() {
		return this.position;
	}

	/**
	 * @return the next unsigned varint
	 * @throws IllegalArgumentException when the stream ends in the middle of a value
	 */
	int next() {
		int result = 0;
		int shift = 0;
		while (true) {
			if (this.position >= this.data.length) {
				throw new IllegalArgumentException("Block data ended in the middle of a varint");
			}
			byte current = this.data[this.position++];
			result |= (current & 0x7F) << shift;
			if ((current & 0x80) == 0) {
				return result;
			}
			shift += 7;
			if (shift > 35) {
				throw new IllegalArgumentException("Block data contains an oversized varint");
			}
		}
	}
}
