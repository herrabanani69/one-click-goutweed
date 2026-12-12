package com.oneclickgoutweed;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class OneClickGoutweedPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(OneClickGoutweedPlugin.class);
		RuneLite.main(args);
	}
}
