package com.banktagdiff;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class BankTagDiffPluginTest {
	public static void main(String[] args) throws Exception {
		ExternalPluginManager.loadBuiltin(BankTagDiffPlugin.class);
		RuneLite.main(args);
	}
}
