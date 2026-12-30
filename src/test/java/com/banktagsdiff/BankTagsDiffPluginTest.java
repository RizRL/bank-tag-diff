package com.banktagsdiff;

import com.banktagsdiff.BankTagsDiffPlugin;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class BankTagsDiffPluginTest {
	public static void main(String[] args) throws Exception {
		ExternalPluginManager.loadBuiltin(BankTagsDiffPlugin.class);
		RuneLite.main(args);
	}
}
