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

import canisius.jim.connections.SequencerConnection;
import canisius.jim.connections.UsbMidiConnection;
import canisius.jim.hardwareparts.HardwarePart;
import canisius.jim.hardwareparts.Lights;
import canisius.jim.hardwareparts.Movable;
import canisius.jim.softwareparts.Heart;
import canisius.jim.softwareparts.SoftwarePart;
import canisius.jim.softwareparts.Voice;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.Sequence;
import javax.sound.midi.Sequencer;
import javax.sound.midi.Track;
import java.util.*;

/**
 * The {@code Ruppet} is the robot's body, containing all hardware and software parts and managing MIDI sequencing.
 *
 * @author Jon Mrowczynski
 */
public final class Ruppet {
	
	//static { System.loadLibrary("KinectEmotionDeterminer"); }
	
	private static final Random random = new Random();
	
	private static final SequencerConnection sequencerConnection = SequencerConnection.instance();
	
	/**
	 * All of the {@code Ruppet}'s {@code Track}'s that are used to sequence commands to the {@code Ruppet}.
	 */
	private final List<Track> tracks = new ArrayList<>();
	
	/**
	 * All of the {@code Ruppet}'s {@code HardwarePart}s. Each {@code HardwarePart} is added when it is initialized.
	 */
	private final Set<HardwarePart> hardwareParts = new HashSet<>();
	
	/**
	 * The lower jaw of the {@code Ruppet}.
	 */
	private final Movable lowerJaw = new Movable(MidiConstants.LOWER_JAW.getMidiNote(), 3, 8, 8);
	
	/**
	 * The right and left lip corners of the {@code Ruppet}.
	 */
	private final Movable lipCorners =
			new Movable(MidiConstants.LEFT_LIP_CORNER.getMidiNote(), 1, 4, 2, MidiConstants.RIGHT_LIP_CORNER.getMidiNote(),
			            Movable.Parallelism.ANTIPARALLEL);
	
	/**
	 * The eyebrows of the {@code Ruppet}.
	 */
	private final Movable eyebrows = new Movable(MidiConstants.EYEBROW.getMidiNote(), 4, 7, 5);
	
	/**
	 * The eyelids of the {@code Ruppet}.
	 */
	private final Movable eyelids = new Movable(MidiConstants.EYELIDS.getMidiNote(), 3, 7, 5);
	
	/**
	 * The eye lights of the {@code Ruppet}.
	 */
	private final Lights lights = new Lights(MidiConstants.LIGHTS.getMidiNote());
	
	/**
	 * All of the {@code Ruppet}'s {@code SoftwarePart}s. Each {@code SoftwarePart} is added when it is initialized.
	 */
	private Set<SoftwarePart> softwareParts;
	
	/**
	 * The component of the {@code Ruppet} that allows it to feel.
	 */
	private Heart heart;
	
	/**
	 * The component of the {@code Ruppet} that allows it to talk.
	 */
	private Voice voice;
	
	/**
	 * The {@code Track} that contains all the blinking {@code MidiEvent}s.
	 */
	private Track blinkingTrack;
	
	/**
	 * Set everything up so that the {@code Ruppet} can have a successful life.
	 */
	public Ruppet() {
		hardwareParts.addAll(List.of(lowerJaw, lipCorners, eyebrows, eyelids, lights));
		/*
		 * The values Sequence.PPQ, 160, and 375 were chosen based on the formula:
		 * ticksPerSecond = resolution * (currentTempoInBeatsPerMinute / 60.0)
		 * such that we would get 1 tick per ms.
		 * ticksPerSecond = 160 * (375 / 60.0) = 1,000[ticks/s] = 1[tick/ms]
		 */
		UsbMidiConnection.instance().getUsbReceiver().ifPresent(sequencerConnection::setReceiver);
		final var midiDevice = sequencerConnection.getMidiDevice();
		midiDevice.ifPresent(sequencer -> {
			sequencer.setTempoInBPM(375);
			sequencer.setLoopCount(Sequencer.LOOP_CONTINUOUSLY);
		});
		try {
			final var actions = new Sequence(Sequence.PPQ, SequencerConnection.RESOLUTION);
			heart = new Heart(this, actions);
			voice = new Voice(this, actions);
			softwareParts = Set.of(heart, voice);
			tracks.add(heart.getTrack());
			tracks.add(voice.getTrack());
			blinkingTrack = actions.createTrack();
			tracks.add(blinkingTrack);
			fillBlinkTrack(blinkingTrack);
			/*
			 * Now that all the Sequence's Tracks have been filled with MidiEvents, add the Sequence to the
			 * Sequencer, otherwise, MidiEvents will not be stored in the Tracks.
			 */
			midiDevice.ifPresent(sequencer -> {
				try { sequencer.setSequence(actions); }
				catch (InvalidMidiDataException e) { throw new RuntimeException(e); }
			});
			muteAllTracks(blinkingTrack);
		}
		catch (final InvalidMidiDataException e) { e.printStackTrace(); }
		Runtime.getRuntime().addShutdownHook(new ReleaseSoul());
	}
	
	/**
	 * Fills {@code blinkingTrack} with MIDI data. The blinking effect is created by turning on and off the two
	 * LED's in
	 * the {@code Ruppet}'s eyes at bound, randomly chosen intervals.
	 *
	 * @param blinkingTrack that contains the timings for the blinking
	 */
	private void fillBlinkTrack(final Track blinkingTrack) {
		final var blink_length = 200;
		final var max_blink_wait = 3500;
		final var eyelidsUp = eyelids.getUpperBoundState();
		final var eyelidsDown = eyelids.getLowerBoundState();
		
		var prev_blink_time = 0;
		
		for (var i = 0; i < 500; ++i) {
			final var next_blink_time = random.nextInt(prev_blink_time, prev_blink_time + max_blink_wait + 1);
			eyelids.addStateToTrack(blinkingTrack, eyelidsDown, prev_blink_time);
			eyelids.addStateToTrack(blinkingTrack, eyelidsUp, next_blink_time);
			prev_blink_time = next_blink_time + blink_length;
		}
	}
	
	/**
	 * Mutes all of the {@code Track}s except for all of the {@code Track}s that are included in the optional argument
	 * {@code excludedTracks}.
	 *
	 * @param excludedTracks that are not to be muted
	 */
	public void muteAllTracks(final Track... excludedTracks) {
		tracks.forEach(track -> {
			final var trackIndex = tracks.indexOf(track);
			final var midiDevice = sequencerConnection.getMidiDevice();
			midiDevice.ifPresent(sequencer -> sequencer.setTrackMute(trackIndex, Arrays.stream(excludedTracks)
					.noneMatch(excludedTrack -> excludedTrack == track)));
		});
	}
	
	/**
	 * Halts the program for {@code ms} milliseconds.
	 *
	 * @param ms that the program should pause
	 */
	public static void pause_ms(final int ms) {
		try { Thread.sleep(ms); }
		catch (final InterruptedException e) { Thread.currentThread().interrupt(); }
	}
	
	/**
	 * Returns a {@code String} representation of the current detected human emotion.
	 *
	 * @return a {@code String} representing the current detected human emotion
	 */
	public native String getCurrentEmotion();
	
	/**
	 * Returns a {@code boolean} representing whether the Kinect has detected a person's face.
	 *
	 * @return a {@code boolean} representing whether the Kinect has detected a person's face
	 */
	public native boolean hasFace();
	
	/**
	 * Returns all of this {@code Ruppet}'s {@code SoftwarePart}s.
	 *
	 * @return all of this {@code Ruppet}'s {@code SoftwarePart}s
	 */
	public Set<SoftwarePart> getSoftwareParts() { return softwareParts; }
	
	/**
	 * Returns this {@code Ruppet}'s {@code Heart}.
	 *
	 * @return this {@code Ruppet}'s {@code Heart}
	 */
	public Heart getHeart() { return heart; }
	
	/**
	 * Returns this {@code Ruppet}'s {@code Voice}.
	 *
	 * @return this {@code Ruppet}'s {@code Voice}
	 */
	public Voice getVoice() { return voice; }
	
	/**
	 * Returns a {@code List} of all of this {@code Ruppet}'s {@code Track}s.
	 *
	 * @return a {@code List} of all of this {@code Ruppet}'s {@code Track}s
	 */
	public List<Track> getTracks() { return tracks; }
	
	/**
	 * Returns the {@code Track} that contains all the blinking {@code MidiEvent}s.
	 *
	 * @return the {@code Track} that contains all the blinking {@code MidiEvent}s
	 */
	public Track getBlinkingTrack() { return blinkingTrack; }
	
	/**
	 * Returns all of this {@code Ruppet}'s {@code HardwarePart}s.
	 *
	 * @return all of this {@code Ruppet}'s {@code HardwarePart}s
	 */
	public Set<HardwarePart> getHardwareParts() { return hardwareParts; }
	
	/**
	 * Returns this {@code Ruppet}'s {@code lowerJaw}.
	 *
	 * @return this {@code Ruppet}'s {@code lowerJaw}
	 */
	public Movable getLowerJaw() { return lowerJaw; }
	
	/**
	 * Returns this {@code Ruppet}'s {@code lipCorners}.
	 *
	 * @return this {@code Ruppet}'s {@code lipCorners}
	 */
	public Movable getLipCorners() { return lipCorners; }
	
	/**
	 * Returns this {@code Ruppet's }{@code eyebrows}.
	 *
	 * @return this {@code Ruppet}'s {@code eyebrows}
	 */
	public Movable getEyebrows() { return eyebrows; }
	
	/**
	 * Returns this {@code Ruppet}'s {@code eyelids}.
	 *
	 * @return this {@code Ruppet}'s {@code eyelids}
	 */
	public Movable getEyelids() { return eyelids; }
	
	/**
	 * Returns this {@code Ruppet}'s {@code lights}.
	 *
	 * @return this {@code Ruppet}'s {@code lights}
	 */
	public Lights getLights() { return lights; }
	
	/**
	 * If the program terminates and one or more {@code Part}s are being operated, no note off {@code MidiMessage}s
	 * will
	 * be sent to shut off those {@code Part}s and they can potentially strain the {@code Ruppet}'s mechanisms
	 * depending
	 * on their last state! Therefore, a Shutdown Hook is implemented to prevent this from occurring.
	 * <p>
	 * The master reset button can be pressed to accomplish the same thing. However, why do something yourself when you
	 * can get a computer to do it for you?
	 */
	private final class ReleaseSoul extends Thread {
		
		@Override public void run() {
			muteAllTracks();
			hardwareParts.forEach(HardwarePart::toNeutral);
			UsbMidiConnection.instance().disconnect();
			sequencerConnection.disconnect();
		}
	}
}