package dev.fpslegacy.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.fpslegacy.FpsLegacy;
import dev.fpslegacy.config.FpsLegacyConfig;
import dev.fpslegacy.config.Profile;
import dev.fpslegacy.config.Tuning;
import dev.fpslegacy.diagnostics.Hooks;
import dev.fpslegacy.diagnostics.Report;
import dev.fpslegacy.monitor.Monitor;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Comandos /fpslegacy. */
public final class Commands {
	private Commands() {
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(ClientCommandManager.literal("fpslegacy")
				.then(profile())
				.then(adjust())
				.then(ClientCommandManager.literal("resolucao")
						.then(ClientCommandManager.argument("porcento",
								IntegerArgumentType.integer(FpsLegacyConfig.MIN_RENDER_SCALE, 100))
								.executes(context -> {
									resolution(context.getSource(),
											IntegerArgumentType.getInteger(context, "porcento"));
									return 1;
								})))
				.then(ClientCommandManager.literal("painel").executes(context -> {
					FpsLegacyConfig config = FpsLegacy.config();
					config.setShowHud(!config.showHud());
					config.save(FpsLegacy.LOGGER);
					reply(context.getSource(), config.showHud() ? "Painel ligado." : "Painel desligado.");
					return 1;
				}))
				.then(ClientCommandManager.literal("status").executes(context -> {
					status(context.getSource());
					return 1;
				}))
				.then(ClientCommandManager.literal("relatorio").executes(context -> {
					FabricClientCommandSource source = context.getSource();
					reply(source, "Medindo por 5 s...");
					Report.write(text -> reply(source, text), task -> source.getClient().execute(task));
					return 1;
				}))
				.then(ClientCommandManager.literal("travadas")
						.executes(context -> {
							Monitor.stutterReport().forEach(line -> reply(context.getSource(), line));
							return 1;
						})
						.then(ClientCommandManager.literal("zerar").executes(context -> {
							Monitor.resetStutters();
							reply(context.getSource(), "Contagem de travadas zerada.");
							return 1;
						})))
				.then(ClientCommandManager.literal("benchmark")
						.then(ClientCommandManager.argument("segundos", IntegerArgumentType.integer(10, 600))
								.executes(context -> {
									reply(context.getSource(), Monitor.startBenchmark(
											IntegerArgumentType.getInteger(context, "segundos")));
									return 1;
								})))
				.then(ClientCommandManager.literal("comparar")
						.then(ClientCommandManager.argument("segundos", IntegerArgumentType.integer(10, 300))
								.executes(context -> {
									reply(context.getSource(), Monitor.startComparison(
											IntegerArgumentType.getInteger(context, "segundos")));
									return 1;
								})))
				.then(ClientCommandManager.literal("parar").executes(context -> {
					if (Monitor.busy()) {
						Monitor.stop("Medição cancelada.");
					} else {
						reply(context.getSource(), "Não há medição em andamento.");
					}
					return 1;
				})));
	}

	private static void resolution(FabricClientCommandSource source, int percent) {
		Monitor.stop("Medição cancelada: a resolução mudou.");
		FpsLegacyConfig config = FpsLegacy.config();
		config.setRenderScale(percent);
		config.save(FpsLegacy.LOGGER);
		reply(source, percent == 100 ? "Resolução normal."
				: "Mundo desenhado em " + percent + "% da resolução. Para voltar: /fpslegacy resolucao 100");
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> profile() {
		LiteralArgumentBuilder<FabricClientCommandSource> node = ClientCommandManager.literal("perfil");
		for (Profile value : Profile.values()) {
			node.then(ClientCommandManager.literal(value.name().toLowerCase(Locale.ROOT))
					.executes(context -> {
						Monitor.stop("Medição cancelada: o perfil mudou.");
						FpsLegacyConfig config = FpsLegacy.config();
						config.setProfile(value);
						config.save(FpsLegacy.LOGGER);
						FpsLegacy.apply();
						reply(context.getSource(), "Perfil " + value
								+ ". O limite de construtores de chunk só muda ao reiniciar o jogo.");
						return 1;
					}));
		}
		return node;
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> adjust() {
		LiteralArgumentBuilder<FabricClientCommandSource> node = ClientCommandManager.literal("ajuste");
		for (Tuning.Setting setting : Tuning.Setting.values()) {
			LiteralArgumentBuilder<FabricClientCommandSource> option = ClientCommandManager.literal(setting.command());
			if (setting.onOff()) {
				option.then(ClientCommandManager.argument("ligado", BoolArgumentType.bool())
						.executes(context -> {
							set(context.getSource(), setting, BoolArgumentType.getBool(context, "ligado") ? 1 : 0);
							return 1;
						}));
			} else {
				option.then(ClientCommandManager.argument("valor", IntegerArgumentType.integer(0, 10000))
						.executes(context -> {
							set(context.getSource(), setting, IntegerArgumentType.getInteger(context, "valor"));
							return 1;
						}));
			}
			node.then(option);
		}
		return node;
	}

	/** Muda só o perfil custom, para não apagar o que já estava nele ao partir de outro perfil. */
	private static void set(FabricClientCommandSource source, Tuning.Setting setting, int value) {
		Monitor.stop("Medição cancelada: um ajuste mudou.");
		FpsLegacyConfig config = FpsLegacy.config();
		config.setCustom(config.custom().with(setting, value));
		config.save(FpsLegacy.LOGGER);
		FpsLegacy.apply();
		reply(source, config.profile() == Profile.CUSTOM
				? "Ajuste aplicado: " + FpsLegacy.tuning()
				: "Salvo no perfil custom. Use /fpslegacy perfil custom para valer.");
	}

	private static void status(FabricClientCommandSource source) {
		reply(source, "Perfil " + FpsLegacy.config().profile() + ": " + FpsLegacy.tuning());
		reply(source, "Resolução do mundo: " + FpsLegacy.renderScale() + "%");
		for (Hooks.Hook hook : Hooks.Hook.values()) {
			reply(source, (Hooks.seen(hook) ? "  [ok] " : "  [não chamado] ") + hook.label());
		}
	}

	private static void reply(FabricClientCommandSource source, String text) {
		source.sendFeedback(Component.literal(text));
	}
}
