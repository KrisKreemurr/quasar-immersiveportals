package qouteall.imm_ptl.core.commands;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import qouteall.imm_ptl.core.portal.animation.TimingFunction;

/** 26.4: a plain word (custom argument types can't be sent to clients any more), parsed here. */
public final class TimingFunctionArgumentType {
    
    public static final ArgumentType<String> instance = StringArgument.word();
    
    public static final DynamicCommandExceptionType exceptionType =
        new DynamicCommandExceptionType(object ->
            Component.literal("Invalid Timing Function " + object)
        );
    
    private TimingFunctionArgumentType() {}
    
    public static TimingFunction get(CommandContext<?> context, String argName) throws CommandSyntaxException {
        String s = context.getArgument(argName, String.class);
        try {
            return TimingFunction.valueOf(s);
        }
        catch (IllegalArgumentException e) {
            throw exceptionType.create(s);
        }
    }
    
    public static void init(IEventBus modEventBus) {
        // 26.4: nothing to register (vanilla argument type)
    }
}
