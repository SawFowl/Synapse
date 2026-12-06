package sawfowl.synapse.commands;

import com.mojang.brigadier.context.CommandContext;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;

import sawfowl.synapse.Permissions;
import sawfowl.synapse.api.Synapse;
import sawfowl.synapse.api.commands.SynapseBrigadierCommand;
import sawfowl.synapse.api.exceptions.CommandException;

public class Sudo extends AbstractCommand {

	@Override
	public int execute(SynapseBrigadierCommand command, CommandContext<CommandSource> context) throws CommandException {
		run(context, command.<Player>getArgument(context, "Player").get(), command.getStringArgument(context, "SpoofChatInput").get());
		return command.success();
	}

	private void run(CommandContext<CommandSource> context, Player player, String spoofChatInput) throws CommandException {
		if(context.getSource() instanceof Player p && player.hasPermission(Permissions.SUDO_IGNORE)) exception(getCommands(p).getSudo().getFail(player));
		context.getSource().sendMessage(getCommands(context.getSource()).getSudo().getSuccess(player, spoofChatInput));
		if(spoofChatInput.startsWith("/") && runCommand(player, (spoofChatInput.contains(" ") ? spoofChatInput.split(" ")[0] : spoofChatInput).replaceFirst("/", ""))) return;
		player.spoofChatInput(spoofChatInput);
	}

	private boolean runCommand(Player player, String command) {
		if(Synapse.getProxy().getCommandManager().hasCommand(command, player)) {
			Synapse.getProxy().getCommandManager().executeAsync(player, command);
			return true;
		}
		return false;
	}

}
