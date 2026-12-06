package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.towson.cosc442.halls7800.world.Direction;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CommandCodecTest {

    @ParameterizedTest
    @MethodSource("timedCommandTokens")
    void decodingPreservesTimedCommandTypeAndArguments(
            String token, Class<? extends Command> expectedType, String expectedArgument) {
        Command decoded = CommandCodec.decode(token);

        assertInstanceOf(expectedType, decoded);
        assertEquals(token, decoded.encode());
        if (decoded instanceof MoveCommand move) {
            assertEquals(Direction.valueOf(expectedArgument), move.direction());
        } else if (decoded instanceof StairsCommand stairs) {
            assertEquals("D".equals(expectedArgument), stairs.isDown());
        } else if (decoded instanceof DropCommand drop) {
            assertEquals(Integer.parseInt(expectedArgument), drop.slot());
        } else if (decoded instanceof UseItemCommand useItem) {
            assertEquals(Integer.parseInt(expectedArgument), useItem.slot());
        } else if (decoded instanceof ThrowCommand thrown) {
            assertEquals(Integer.parseInt(expectedArgument), thrown.slot());
        }
    }

    @ParameterizedTest
    @MethodSource("menuActionTokens")
    void decodingMenuActionTokensReturnsNull(String token) {
        assertNull(CommandCodec.decode(token));
    }

    @ParameterizedTest(name = "{index}: malformed token {0}")
    @MethodSource("malformedOrUnsupportedTokens")
    void decodingMalformedOrUnsupportedTokensThrows(String token) {
        assertThrows(IllegalArgumentException.class, () -> CommandCodec.decode(token));
    }

    @Test
    void decodingNullTokenReportsMalformedInput() {
        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class, () -> CommandCodec.decode(null));

        assertEquals("Malformed token 'null'", exception.getMessage());
    }

    private static Stream<Arguments> timedCommandTokens() {
        Stream<Arguments> fixedTokens = Stream.of(
                Arguments.of("W", WaitCommand.class, ""),
                Arguments.of("F", SearchCommand.class, ""),
                Arguments.of("G", PickUpCommand.class, ""),
                Arguments.of("S:D", StairsCommand.class, "D"),
                Arguments.of("S:U", StairsCommand.class, "U"),
                Arguments.of("X:*", CloseDoorCommand.class, "*"),
                Arguments.of("X:NORTH", CloseDoorCommand.class, "NORTH"),
                Arguments.of("R:0", DropCommand.class, "0"),
                Arguments.of("U:25", UseItemCommand.class, "25"),
                Arguments.of("T:1", ThrowCommand.class, "1"));
        Stream<Arguments> movementTokens = Arrays.stream(Direction.values())
                .map(direction -> Arguments.of(
                        "M:" + direction.name(), MoveCommand.class, direction.name()));
        return Stream.concat(fixedTokens, movementTokens);
    }

    private static Stream<Arguments> menuActionTokens() {
        return Stream.of(
                Arguments.of("BUY:1"),
                Arguments.of("SELL:2"),
                Arguments.of("PERK:PRECISION"),
                Arguments.of("SHOP:CLOSE"));
    }

    private static Stream<Arguments> malformedOrUnsupportedTokens() {
        return Stream.of(
                Arguments.of("M"),
                Arguments.of("M:NOT_A_DIRECTION"),
                Arguments.of("S"),
                Arguments.of("S:"),
                Arguments.of("S:NOT_A_DIRECTION"),
                Arguments.of("S:D:EXTRA"),
                Arguments.of("S:U:EXTRA"),
                Arguments.of("X"),
                Arguments.of("X:NOT_A_DIRECTION"),
                Arguments.of("R"),
                Arguments.of("R:not-a-number"),
                Arguments.of("U"),
                Arguments.of("U:"),
                Arguments.of("T"),
                Arguments.of("T:not-a-number"),
                Arguments.of("UNKNOWN"));
    }
}
