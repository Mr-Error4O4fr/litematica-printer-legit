package me.aleksilassila.litematica.printer;

import net.fabricmc.loader.api.FabricLoader;

public class PrinterReference
{
	public static final String MOD_ID = "litematica_printer";
	public static final String MOD_KEY = "litematica-printer"; // For lang files since they shouldn't use a '_'
	public static final String MOD_NAME = "Litematica Printer Legit";
	public static final String MOD_VERSION = version(MOD_ID);
	public static final String MOD_STRING = MOD_ID + "-" + version("minecraft") + "-" + MOD_VERSION;

	private static String version(String mod)
	{
		return FabricLoader.getInstance().getModContainer(mod)
				.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}
}
