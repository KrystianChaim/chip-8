package com.chip8.unit;

import com.chip8.core.CpuState;
import com.chip8.core.Display;
import com.chip8.core.Keypad;
import com.chip8.core.Memory;
import com.chip8.core.SamplePrograms;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Chip8UnitTests {

    @Test
    void memoryWriteAndReadShouldMaskValueToSingleByte() {
        // Arrange
        Memory memory = new Memory();
        int address = 0x250;
        int overflowValue = 0x1AB;

        // Act
        memory.write(address, overflowValue);
        int result = memory.read(address);

        // Assert
        assertEquals(0xAB, result);
    }

    @Test
    void memoryReadOutOfBoundsShouldThrowException() {
        // Arrange
        Memory memory = new Memory();
        int invalidAddress = Memory.RAM_SIZE;

        // Act & Assert
        assertThrows(IndexOutOfBoundsException.class, () -> memory.read(invalidAddress));
    }

    @Test
    void memoryLoadRomShouldPlaceBytesAtProgramStartAddress() {
        // Arrange
        Memory memory = new Memory();
        byte[] rom = {0x60, 0x0A, 0x12, 0x00};

        // Act
        memory.loadRom(rom);

        // Assert
        assertEquals(0x60, memory.read(Memory.PROGRAM_START_ADDRESS));
        assertEquals(0x0A, memory.read(Memory.PROGRAM_START_ADDRESS + 1));
        assertEquals(0x12, memory.read(Memory.PROGRAM_START_ADDRESS + 2));
        assertEquals(0x00, memory.read(Memory.PROGRAM_START_ADDRESS + 3));
    }

    @Test
    void memoryLoadRomOversizedShouldThrowIllegalArgumentException() {
        // Arrange
        Memory memory = new Memory();
        byte[] oversizedRom = new byte[Memory.MAX_ROM_SIZE + 1];

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> memory.loadRom(oversizedRom));
    }

    @Test
    void memoryLoadRomNullShouldThrowIllegalArgumentException() {
        // Arrange
        Memory memory = new Memory();

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> memory.loadRom(null));
    }

    @Test
    void memoryResetShouldRestoreBuiltInFontsetAtBaseAddress() {
        // Arrange
        Memory memory = new Memory();
        memory.write(Memory.FONTSET_START_ADDRESS, 0x00);

        // Act
        memory.reset();

        // Assert
        assertEquals(0xF0, memory.read(Memory.FONTSET_START_ADDRESS));
        assertEquals(0xF0, memory.read(Memory.FONTSET_START_ADDRESS + 4));
        assertEquals(0xF0, memory.read(Memory.FONTSET_START_ADDRESS + 12 * 5));
    }

    @Test
    void displayTogglePixelShouldDetectCollisionOnSecondToggle() {
        // Arrange
        Display display = new Display();

        // Act
        boolean firstCollision = display.togglePixel(10, 5);
        boolean pixelAfterFirst = display.getPixel(10, 5);
        boolean secondCollision = display.togglePixel(10, 5);
        boolean pixelAfterSecond = display.getPixel(10, 5);

        // Assert
        assertFalse(firstCollision);
        assertTrue(pixelAfterFirst);
        assertTrue(secondCollision);
        assertFalse(pixelAfterSecond);
    }

    @Test
    void displayShouldWrapCoordinatesModuloDimensions() {
        // Arrange
        Display display = new Display();

        // Act
        display.togglePixel(Display.WIDTH + 3, -1);

        // Assert
        assertTrue(display.getPixel(3, Display.HEIGHT - 1));
    }

    @Test
    void displayClearShouldTurnOffAllPixels() {
        // Arrange
        Display display = new Display();
        display.togglePixel(0, 0);
        display.togglePixel(Display.WIDTH - 1, Display.HEIGHT - 1);

        // Act
        display.clear();

        // Assert
        assertFalse(display.getPixel(0, 0));
        assertFalse(display.getPixel(Display.WIDTH - 1, Display.HEIGHT - 1));
    }

    @Test
    void keypadShouldTrackPressedKeysAndReturnLowestPressedIndex() {
        // Arrange
        Keypad keypad = new Keypad();

        // Act
        keypad.setKeyState(0xA, true);
        keypad.setKeyState(0x5, true);
        OptionalInt firstPressed = keypad.getFirstPressedKey();

        // Assert
        assertTrue(keypad.isKeyPressed(0xA));
        assertTrue(keypad.isKeyPressed(0x5));
        assertEquals(OptionalInt.of(0x5), firstPressed);
    }

    @Test
    void keypadResetShouldReleaseAllKeys() {
        // Arrange
        Keypad keypad = new Keypad();
        keypad.setKeyState(0x3, true);
        keypad.setKeyState(0xF, true);

        // Act
        keypad.reset();

        // Assert
        assertFalse(keypad.isKeyPressed(0x3));
        assertFalse(keypad.isKeyPressed(0xF));
        assertTrue(keypad.getFirstPressedKey().isEmpty());
    }

    @Test
    void keypadInvalidIndexShouldThrowException() {
        // Arrange
        Keypad keypad = new Keypad();

        // Act & Assert
        assertThrows(IndexOutOfBoundsException.class, () -> keypad.setKeyState(Keypad.KEY_COUNT, true));
    }

    @Test
    void cpuStateShouldDefensivelyCopyRegistersAndStack() {
        // Arrange
        int[] registers = new int[16];
        int[] stack = new int[16];
        registers[0] = 42;
        stack[0] = 0x208;
        CpuState state = new CpuState(registers, 0x300, 0x204, stack, 1, 5, 2);

        // Act
        registers[0] = 99;
        stack[0] = 0x999;
        int[] returnedRegisters = state.registers();
        returnedRegisters[0] = 77;

        // Assert
        assertEquals(42, state.registers()[0]);
        assertEquals(0x208, state.stack()[0]);
    }

    @Test
    void sampleProgramsShouldContainSixValidRomsWithinMemoryLimit() {
        // Arrange & Act
        Map<String, byte[]> programs = SamplePrograms.getBuiltInPrograms();

        // Assert
        assertEquals(6, programs.size());
        for (byte[] rom : programs.values()) {
            assertNotNull(rom);
            assertTrue(rom.length > 0 && rom.length <= Memory.MAX_ROM_SIZE);
        }
    }
}