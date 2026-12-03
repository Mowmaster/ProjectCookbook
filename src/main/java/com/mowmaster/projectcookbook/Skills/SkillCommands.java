package com.mowmaster.projectcookbook.Skills;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

/**
 * Testing commands (game masters):
 * <pre>
 * /cookbook skills &lt;players&gt; give &lt;skill|all&gt; &lt;levels&gt;    raise by that many levels (stars)
 * /cookbook skills &lt;players&gt; remove &lt;skill|all&gt; &lt;levels&gt;  lower by that many levels
 * /cookbook skills &lt;players&gt; set &lt;skill|all&gt; &lt;level&gt;       set to a level, 0 (Novice 1 star) to 14 (Master 3 stars)
 * /cookbook skills &lt;players&gt; xp &lt;skill|all&gt; &lt;amount&gt;       add experience
 * </pre>
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class SkillCommands {
    private SkillCommands() {}

    private static final SuggestionProvider<CommandSourceStack> SKILLS = (context, builder) ->
            SharedSuggestionProvider.suggest(Stream.concat(Stream.of("all"), Stream.of(Skill.values()).map(Skill::getSerializedName)), builder);

    private interface Change {
        void apply(ServerPlayer player, Skill skill, int amount);
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("cookbook")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("skills")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(change("give", 1, (player, skill, levels) -> Skills.setLevel(player, skill, Skills.level(player, skill) + levels)))
                                .then(change("remove", 1, (player, skill, levels) -> Skills.setLevel(player, skill, Skills.level(player, skill) - levels)))
                                .then(change("set", 0, Skills::setLevel))
                                .then(change("xp", 1, Skills::award)))));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> change(String name, int min, Change change) {
        return Commands.literal(name)
                .then(Commands.argument("skill", StringArgumentType.word()).suggests(SKILLS)
                        .then(Commands.argument("amount", IntegerArgumentType.integer(min))
                                .executes(context -> run(context, name, change))));
    }

    private static int run(CommandContext<CommandSourceStack> context, String name, Change change) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        String skillName = StringArgumentType.getString(context, "skill");
        int amount = IntegerArgumentType.getInteger(context, "amount");
        List<Skill> skills = new ArrayList<>();
        if (skillName.equalsIgnoreCase("all")) skills.addAll(List.of(Skill.values()));
        else {
            Skill skill = Skill.byName(skillName);
            if (skill == null) {
                context.getSource().sendFailure(Component.translatable("commands." + PCReferences.MODID + ".skills.unknown", skillName));
                return 0;
            }
            skills.add(skill);
        }
        for (ServerPlayer player : players) {
            for (Skill skill : skills) change.apply(player, skill, amount);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands." + PCReferences.MODID + ".skills.done", name, skillName, amount, players.size()), true);
        return players.size();
    }
}
