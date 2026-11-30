package dev.arakiel.gemini.event.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.arakiel.gemini.event.GeminiEvent;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import java.util.Objects;

public class RegisterCommandsEvent extends GeminiEvent {
    private final CommandDispatcher<CommandSourceStack> dispatcher;
    private final Commands.CommandSelection environment;
    private final CommandBuildContext context;

    public RegisterCommandsEvent(
            CommandDispatcher<CommandSourceStack> dispatcher,
            Commands.CommandSelection environment,
            CommandBuildContext context
    ) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
        this.environment = Objects.requireNonNull(environment, "environment");
        this.context = Objects.requireNonNull(context, "context");
    }

    public CommandDispatcher<CommandSourceStack> getDispatcher() {
        return this.dispatcher;
    }

    public Commands.CommandSelection getCommandSelection() {
        return this.environment;
    }

    public CommandBuildContext getBuildContext() {
        return this.context;
    }
}
