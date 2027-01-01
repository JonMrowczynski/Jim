/*
 * MIT License
 *
 * Copyright (c) 2013-2023 Jon Mrowczynski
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
 */

package canisius.jim.ruppet;

/**
 * MIDI note and velocity constants for the {@code Ruppet}'s hardware parts.
 *
 * @author Jon Mrowczynski
 */
public enum MidiConstants {
	
	/**
	 * The MIDI note that is associated with the servo motor that controls the {@code Ruppet}'s eyebrow.
	 */
	EYEBROW(0x3C), // Servo 1 C4
	
	/**
	 * The MIDI note that is associated with the servo motor that controls the {@code Ruppet}'s left lip corner.
	 */
	LEFT_LIP_CORNER(0x3E), // Servo 2 D4
	
	/**
	 * The MIDI note that is associated with the servo motor that controls the {@code Ruppet}'s right lip corner.
	 */
	RIGHT_LIP_CORNER(0x40), // Servo 3 E4
	
	/**
	 * The MIDI note that is associated with the servo motor that controls the {@code Ruppet}'s lower jaw.
	 */
	LOWER_JAW(0x43), // Servo 4 G4
	
	/**
	 * The MIDI note that is associated with the servo motor that controls the {@code Ruppet}'s eyelids.
	 */
	EYELIDS(0x45), // Servo 5 A4
	
	/**
	 * The MIDI note that is associated with the sixth servo motor. Currently, this is not used in our {@code Ruppet}.
	 */
	SERVO6(0x48), // Servo 6 C5
	
	/**
	 * The MIDI note that is associated with the eye lights of the {@code Ruppet}.
	 */
	LIGHTS(0x4A); // Lights D5
	
	/**
	 * The maximum MIDI velocity value.
	 */
	public static final byte MAX_VELOCITY = 10;
	
	/**
	 * The minimum MIDI velocity value.
	 */
	public static final byte MIN_VELOCITY = 0;
	
	private final byte midiNote;
	
	MidiConstants(final int midiNote) { this.midiNote = (byte) midiNote; }
	
	/**
	 * Returns the MIDI note value for this hardware part.
	 */
	public byte getMidiNote() { return midiNote; }
}
