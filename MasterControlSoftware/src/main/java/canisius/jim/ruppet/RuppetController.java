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

import javax.sound.midi.Sequencer;
import java.util.InputMismatchException;

/**
 * Handles all CLI user interaction for the {@code Ruppet}.
 *
 * @author Jon Mrowczynski
 */
public final class RuppetController {
	
	private static final SequencerConnection sequencerConnection = SequencerConnection.instance();
	
	private static final String LIVE_PROMPT = """
			Would you like to...
			1. Go into manual emotion demo mode?
			2. Go into manual FAU demo mode?
			3. Run Steve Scripts?
			4. Go into mirror mode?
			5. Go back to sleep?
				Choice: """;
	
	private static final String EMOTION_DEMO_PROMPT = """
			1. Neutral
			2. Happy
			3. Sad
			4. Angry
			5. Scared
			6. Smile
			9. To Exit
				Choice: """;
	
	private static final String FAU_DEMO_PROMPT = """
			1. Eyebrow up
			2. Eyebrow neutral
			3. Eyebrow down
			4. Lower Jaw up
			5. Lower Jaw neutral
			6. Lower Jaw down
			7. Lip Corners up
			8. Lip Corners neutral
			9. Lip Corners down
			10. Eyelids up
			11. Eyelids neutral
			12. Eyelids down
			20. To Go Back
				Choice: """;
	
	private final Ruppet ruppet;
	
	public RuppetController(final Ruppet ruppet) {
		this.ruppet = ruppet;
	}
	
	/**
	 * Allows the {@code Ruppet} to interact with people by asking for user input from the keyboard using a CLI.
	 */
	public void live() {
		var choice = -1;
		ruppet.getLights().on();
		sequencerConnection.getMidiDevice().ifPresent(Sequencer::start);
		do {
			ruppet.muteAllTracks(ruppet.getBlinkingTrack());
			try { choice = Integer.parseInt(IO.readln(LIVE_PROMPT)); }
			catch (final InputMismatchException e) { choice = -1; }
			IO.println();
			switch (choice) {
				case 1 -> manualEmotionDemoMode();
				case 2 -> manualFAUDemoMode();
				case 3 -> runSteveScript();
				case 4 -> mirrorMode();
				case 5 -> goToSleep();
				default -> IO.println("Sorry, that's not an option.");
			}
		} while (choice != 5);
	}
	
	/**
	 * Allows the user to determine which {@code Emotion} the {@code Ruppet} should display using a CLI.
	 */
	private void manualEmotionDemoMode() {
		var heart = ruppet.getHeart();
		var emotionChoice = -1;
		do {
			try { emotionChoice = Integer.parseInt(IO.readln(EMOTION_DEMO_PROMPT)); }
			catch (final InputMismatchException e) { emotionChoice = -1; }
			IO.println();
			switch (emotionChoice) {
				case 1 -> heart.feel(heart.getNeutral());
				case 2 -> heart.feel(heart.getHappy());
				case 3 -> heart.feel(heart.getSad());
				case 4 -> heart.feel(heart.getAngry());
				case 5 -> heart.feel(heart.getScared());
				case 6 -> heart.feel(heart.getSmile());
				case 9 -> IO.println("Exited manual demo mode");
				default -> IO.println("That is not an option.");
			}
			// Display the specified emotion for a couple of seconds.
			if (emotionChoice != 9) { Ruppet.pause_ms(2000); }
		} while (emotionChoice != 9);
	}
	
	/**
	 * Allows the user to determine which FAU they would like the {@code Ruppet} to display using a CLI.
	 */
	private void manualFAUDemoMode() {
		var eyebrows = ruppet.getEyebrows();
		var lowerJaw = ruppet.getLowerJaw();
		var lipCorners = ruppet.getLipCorners();
		var eyelids = ruppet.getEyelids();
		
		var fauChoice = -1;
		do {
			try { fauChoice = Integer.parseInt(IO.readln(FAU_DEMO_PROMPT)); }
			catch (final InputMismatchException e) { fauChoice = -1; }
			switch (fauChoice) {
				case 1 -> eyebrows.toUpperBound();
				case 2 -> eyebrows.toNeutral();
				case 3 -> eyebrows.toLowerBound();
				case 4 -> lowerJaw.toUpperBound();
				case 5 -> lowerJaw.toNeutral();
				case 6 -> lowerJaw.toLowerBound();
				case 7 -> lipCorners.toUpperBound();
				case 8 -> lipCorners.toNeutral();
				case 9 -> lipCorners.toLowerBound();
				case 10 -> eyelids.toLowerBound();
				case 11 -> eyelids.toNeutral();
				case 12 -> eyelids.toUpperBound();
				default -> IO.println("That is not an available option");
			} // end of switch
		} while (fauChoice != 20);
	}
	
	/**
	 * Runs the scripted demo that our friend Steve was so kind to record for us. :)
	 */
	private void runSteveScript() {
		IO.println();
		final var midiDevice = sequencerConnection.getMidiDevice();
		midiDevice.ifPresent(sequencer -> {
			sequencer.stop();
			sequencer.setMicrosecondPosition(0);
		});
		ruppet.getVoice().givePresentation();
	}
	
	/**
	 * Allows the {@code Ruppet} to display the {@code Emotion} that it thinks that the human is emoting.
	 */
	private void mirrorMode() {
		var heart = ruppet.getHeart();
		do {
			heart.feel(switch (ruppet.getCurrentEmotion()) {
				case "HAPPY" -> heart.getHappy();
				case "SAD" -> heart.getSad();
				case "ANGRY" -> heart.getAngry();
				default -> heart.getNeutral();
			});
		} while (ruppet.hasFace());
	}
	
	/**
	 * Terminates the program. This is done through the Shutdown Hook since it is always called when the program is
	 * terminated using {@code System.exit(0)}.
	 */
	private void goToSleep() {
		IO.println("\nOkay, I was getting tired anyway.");
		Ruppet.pause_ms(2000);
		System.exit(0);
	}
}
