package qouteall.imm_ptl.core.commands;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.arguments.StringArgument;
import net.neoforged.bus.api.IEventBus;

/**
 * 26.4: the rest of the command line as a greedy string (custom argument types can't be sent to clients any
 * more, so the sub-command's own suggestions are gone).
 */
public final class SubCommandArgumentType {
    
    public static final ArgumentType<String> instance = StringArgument.greedyString();
    
    private SubCommandArgumentType() {}
    
    public static String get(final CommandContext<?> context, final String name) {
        return context.getArgument(name, String.class);
    }
    
    public static void init(IEventBus modEventBus) {
        // 26.4: nothing to register (vanilla argument type)
    }
}
