package com.silverfog.dropstackbutone;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DropStackButOneClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("dropstackbutone");

	@Override
	public void onInitializeClient() {
		LOGGER.info("DropStackButOne charge - bouton 4 de la souris actif sur les slots d'inventaire");
	}
}
