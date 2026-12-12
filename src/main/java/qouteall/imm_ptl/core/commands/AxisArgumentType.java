package qouteall.imm_ptl.core.commands;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;

/**
 * 26.4: custom Brigadier argument types can't be sent to clients any more (only vanilla's serializable ones),
 * so the axis is a plain word, parsed here.
 */
public final class AxisArgumentType {
    
    public static final ArgumentType<String> instance = StringArgument.word();
    
    public static final DynamicCommandExceptionType exceptionType =
        new DynamicCommandExceptionType(object ->
            Component.literal("Invalid Axis " + object)
        );
    
    private AxisArgumentType() {}
    
    public static <S> Direction.Axis getAxis(CommandContext<S> context, String argName) throws CommandSyntaxException {
        String s = context.getArgument(argName, String.class);
        return switch (s) {
            case "x", "X" -> Direction.Axis.X;
            case "y", "Y" -> Direction.Axis.Y;
            case "z", "Z" -> Direction.Axis.Z;
            default -> throw exceptionType.create(s);
        };
    }
    
    public static void init(IEventBus modEventBus) {
        // 26.4: nothing to register (vanilla argument type)
    }
}
