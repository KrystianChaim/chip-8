package com.chip8.integration;

import com.chip8.core.Chip8Observer;
import com.chip8.core.Cpu;
import com.chip8.core.CpuState;
import com.chip8.core.Display;
import com.chip8.core.Keypad;
import com.chip8.core.Memory;
import com.chip8.core.SamplePrograms;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Chip8IntegrationTests {

    private Memory memory;
    private Display display;
    private Keypad keypad;
    private Cpu cpu;
    private RecordingObserver observer;

    @BeforeEach
    void setUp() {
        memory = new Memory();
        display = new Display();
        keypad = new Keypad();
        cpu = new Cpu(memory, display, keypad);
        observer = new RecordingObserver();
        cpu.addObserver(observer);
    }

    @Test
    void arithmeticAddWithCarryShouldWrapResultAndSetVfFlag() {
        // Arrange
        loadOpcodes(
                0x60, 0xF0, // LD V0, 240
                0x61, 0x20, // LD V1, 32
                0x80, 0x14  // ADD V0, V1
        );

        // Act
        executeSteps(3);

        // Assert
        assertEquals(0x10, cpu.getRegister(0));
        assertEquals(1, cpu.getRegister(0xF));
        assertEquals(0x206, cpu.getProgramCounter());
    }

    @Test
    void arithmeticSubtractWithBorrowShouldHandleUnderflow() {
        // Arrange
        loadOpcodes(
                0x60, 0x05, // LD V0, 5
                0x61, 0x0A, // LD V1, 10
                0x80, 0x15  // SUB V0, V1
        );

        // Act
        executeSteps(3);

        // Assert
        assertEquals(0xFB, cpu.getRegister(0));
        assertEquals(0, cpu.getRegister(0xF));
    }

    @Test
    void sumLoopSampleProgramShouldComputeSumOneToFive() {
        // Arrange
        byte[] rom = SamplePrograms.getBuiltInPrograms().get("Arithmetic Loop");
        memory.loadRom(rom);

        // Act
        executeSteps(25);

        // Assert
        assertEquals(15, cpu.getRegister(0));
        assertEquals(0, cpu.getRegister(1));
        assertEquals(0x20C, cpu.getProgramCounter());
    }

    @Test
    void subroutineCallAndReturnShouldRestoreProgramCounterAndStackPointer() {
        // Arrange
        loadOpcodes(
                0x22, 0x06, // 0x200: CALL 0x206
                0x60, 0x42, // 0x202: LD V0, 0x42
                0x12, 0x04, // 0x204: JP 0x204
                0x61, 0x99, // 0x206: LD V1, 0x99
                0x00, 0xEE  // 0x208: RET
        );

        // Act
        executeSteps(4);

        // Assert
        assertEquals(0x99, cpu.getRegister(1));
        assertEquals(0x42, cpu.getRegister(0));
        assertEquals(0, cpu.getStackPointer());
        assertEquals(0x204, cpu.getProgramCounter());
    }

    @Test
    void nestedCallsExceedingStackLimitShouldThrowOverflowException() {
        // Arrange
        loadOpcodes(
                0x22, 0x00 // 0x200: recursive CALL 0x200
        );
        executeSteps(16);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> cpu.step());
        assertEquals(16, cpu.getStackPointer());
    }

    @Test
    void returnWithEmptyStackShouldThrowUnderflowException() {
        // Arrange
        loadOpcodes(
                0x00, 0xEE // RET with SP == 0
        );

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> cpu.step());
    }

    @Test
    void drawSpriteShouldRenderPixelDetectCollisionAndNotifyObserver() {
        // Arrange
        loadOpcodes(
                0x60, 0x02, // 0x200: LD V0, 2 (X)
                0x61, 0x03, // 0x202: LD V1, 3 (Y)
                0xA2, 0x0C, // 0x204: LD I, 0x20C
                0xD0, 0x11, // 0x206: DRW V0, V1, 1 (turns pixel ON)
                0xD0, 0x11, // 0x208: DRW V0, V1, 1 (collision, turns pixel OFF)
                0x00, 0x00, // 0x20A: padding
                0x80, 0x00  // 0x20C: 1x1 sprite
        );

        // Act
        executeSteps(4);
        boolean litAfterFirstDraw = display.getPixel(2, 3);
        int flagAfterFirstDraw = cpu.getRegister(0xF);
        cpu.step();

        // Assert
        assertTrue(litAfterFirstDraw);
        assertEquals(0, flagAfterFirstDraw);
        assertFalse(display.getPixel(2, 3));
        assertEquals(1, cpu.getRegister(0xF));
        assertEquals(2, observer.screenUpdates);
    }

    @Test
    void clearScreenOpcodeShouldEraseDisplayAndNotifyObserver() {
        // Arrange
        display.togglePixel(5, 5);
        loadOpcodes(
                0x00, 0xE0 // CLS
        );

        // Act
        cpu.step();

        // Assert
        assertFalse(display.getPixel(5, 5));
        assertEquals(1, observer.screenUpdates);
    }

    @Test
    void waitForKeyInstructionShouldBlockUntilKeyIsPressed() {
        // Arrange
        loadOpcodes(
                0xF2, 0x0A // LD V2, K
        );

        // Act
        cpu.step();
        int pcWhileBlocked = cpu.getProgramCounter();
        keypad.setKeyState(0x7, true);
        cpu.step();

        // Assert
        assertEquals(0x200, pcWhileBlocked);
        assertEquals(0x7, cpu.getRegister(2));
        assertEquals(0x202, cpu.getProgramCounter());
    }

    @Test
    void bcdInstructionShouldStoreHundredsTensAndOnesInMemory() {
        // Arrange
        loadOpcodes(
                0x60, 0xEA, // LD V0, 234 (0xEA)
                0xA3, 0x00, // LD I, 0x300
                0xF0, 0x33  // LD B, V0
        );

        // Act
        executeSteps(3);

        // Assert
        assertEquals(2, memory.read(0x300));
        assertEquals(3, memory.read(0x301));
        assertEquals(4, memory.read(0x302));
    }

    @Test
    void registerDumpAndLoadOpcodesShouldRoundTripThroughMemory() {
        // Arrange
        loadOpcodes(
                0x60, 0x11, // LD V0, 0x11
                0x61, 0x22, // LD V1, 0x22
                0x62, 0x33, // LD V2, 0x33
                0xA3, 0x00, // LD I, 0x300
                0xF2, 0x55, // LD [I], V2
                0x60, 0x00, // LD V0, 0
                0x61, 0x00, // LD V1, 0
                0x62, 0x00, // LD V2, 0
                0xF2, 0x65  // LD V2, [I]
        );

        // Act
        executeSteps(9);

        // Assert
        assertEquals(0x11, memory.read(0x300));
        assertEquals(0x22, memory.read(0x301));
        assertEquals(0x33, memory.read(0x302));
        assertEquals(0x11, cpu.getRegister(0));
        assertEquals(0x22, cpu.getRegister(1));
        assertEquals(0x33, cpu.getRegister(2));
    }

    @Test
    void soundTimerShouldTriggerObserverOnlyWhenReachingZero() {
        // Arrange
        loadOpcodes(
                0x60, 0x02, // LD V0, 2
                0xF0, 0x18  // LD ST, V0
        );
        executeSteps(2);

        // Act
        cpu.tickTimers();
        int triggersAtOne = observer.soundTriggers;
        cpu.tickTimers();
        int triggersAtZero = observer.soundTriggers;
        cpu.tickTimers();

        // Assert
        assertEquals(0, triggersAtOne);
        assertEquals(1, triggersAtZero);
        assertEquals(1, observer.soundTriggers);
    }

    @Test
    void mementoSnapshotShouldRestoreFullCpuStateAfterFurtherExecution() {
        // Arrange
        loadOpcodes(
                0x60, 0x0A, // 0x200: LD V0, 10
                0xA2, 0x50, // 0x202: LD I, 0x250
                0x61, 0x02, // 0x204: LD V1, 2
                0xF1, 0x15, // 0x206: LD DT, V1
                0x60, 0xFF, // 0x208: LD V0, 255
                0xA3, 0x00  // 0x20A: LD I, 0x300
        );
        executeSteps(4);
        CpuState snapshot = cpu.createSnapshot();

        // Act
        executeSteps(2);
        cpu.tickTimers();
        cpu.restoreSnapshot(snapshot);

        // Assert
        assertEquals(10, cpu.getRegister(0));
        assertEquals(2, cpu.getRegister(1));
        assertEquals(0x250, cpu.getIndexRegister());
        assertEquals(2, cpu.getDelayTimer());
        assertEquals(0x208, cpu.getProgramCounter());
    }

    @Test
    void keypadEchoSampleProgramShouldDrawPressedHexDigitAndSkipWhenHeld() {
        // Arrange
        byte[] rom = SamplePrograms.getBuiltInPrograms().get("Keypad HEX Echo");
        memory.loadRom(rom);
        keypad.setKeyState(0xC, true);

        // Act
        executeSteps(10);

        // Assert
        assertEquals(0xC, cpu.getRegister(2));
        assertEquals(0x08C, cpu.getIndexRegister());
        assertEquals(3, cpu.getSoundTimer());
        assertTrue(display.getPixel(30, 13));
        assertTrue(display.getPixel(33, 13));
        assertFalse(display.getPixel(31, 14));
        assertEquals(3, observer.screenUpdates);
        assertEquals(0x216, cpu.getProgramCounter());
    }

    private void loadOpcodes(int... values) {
        byte[] rom = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            rom[i] = (byte) (values[i] & 0xFF);
        }
        memory.loadRom(rom);
    }

    private void executeSteps(int count) {
        for (int i = 0; i < count; i++) {
            cpu.step();
        }
    }

    private static class RecordingObserver implements Chip8Observer {
        private int screenUpdates;
        private int soundTriggers;

        @Override
        public void onScreenUpdated() {
            screenUpdates++;
        }

        @Override
        public void onSoundTriggered() {
            soundTriggers++;
        }
    }
}