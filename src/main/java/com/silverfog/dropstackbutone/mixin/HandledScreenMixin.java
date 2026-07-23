package com.silverfog.dropstackbutone.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin<T extends ScreenHandler> {

	// Bouton lateral souris (bouton 4) = code GLFW 3
	private static final int MOUSE_BUTTON_4 = 3;

	@Shadow
	@Nullable
	protected Slot focusedSlot;

	@Shadow
	protected T handler;

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void dropstackbutone$onMouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
		if (button != MOUSE_BUTTON_4) {
			return;
		}
		if (this.focusedSlot == null) {
			return;
		}

		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.interactionManager == null) {
			return;
		}

		// On ne touche a rien si le joueur a deja un item sur le curseur
		if (!this.handler.getCursorStack().isEmpty()) {
			return;
		}

		ItemStack stack = this.focusedSlot.getStack();
		if (stack.isEmpty() || stack.getCount() <= 1) {
			return;
		}

		int syncId = this.handler.syncId;
		int slotId = this.focusedSlot.id;
		Slot sourceSlot = this.focusedSlot;

		// Slots appartenant a un conteneur ouvert (coffre, shulker box, etc.), donc
		// tout ce qui n'est PAS l'inventaire du joueur lui-meme
		List<Slot> containerSlots = new ArrayList<>();
		for (Slot s : this.handler.slots) {
			if (s == sourceSlot) continue;
			if (s.inventory == client.player.getInventory()) continue;
			containerSlots.add(s);
		}

		// Pas de conteneur ouvert (juste l'inventaire du joueur) : on ne fait rien
		if (containerSlots.isEmpty()) {
			cir.setReturnValue(true);
			return;
		}

		// 1. Ramasse tout le stack sur le curseur (clic gauche)
		client.interactionManager.clickSlot(syncId, slotId, 0, SlotActionType.PICKUP, client.player);
		// 2. Repose 1 exemplaire dans le slot d'origine (clic droit)
		client.interactionManager.clickSlot(syncId, slotId, 1, SlotActionType.PICKUP, client.player);

		// 3a. Fusionne d'abord avec des piles existantes du meme objet dans le conteneur
		for (Slot s : containerSlots) {
			ItemStack cursor = this.handler.getCursorStack();
			if (cursor.isEmpty()) break;
			ItemStack slotStack = s.getStack();
			if (!slotStack.isEmpty()
					&& ItemStack.areItemsAndComponentsEqual(slotStack, cursor)
					&& slotStack.getCount() < s.getMaxItemCount(slotStack)
					&& s.canInsert(cursor)) {
				client.interactionManager.clickSlot(syncId, s.id, 0, SlotActionType.PICKUP, client.player);
			}
		}
		// 3b. Puis les slots vides du conteneur
		for (Slot s : containerSlots) {
			ItemStack cursor = this.handler.getCursorStack();
			if (cursor.isEmpty()) break;
			if (s.getStack().isEmpty() && s.canInsert(cursor)) {
				client.interactionManager.clickSlot(syncId, s.id, 0, SlotActionType.PICKUP, client.player);
			}
		}

		// 4. Conteneur plein : on annule proprement en remettant tout dans le slot d'origine
		if (!this.handler.getCursorStack().isEmpty()) {
			client.interactionManager.clickSlot(syncId, slotId, 0, SlotActionType.PICKUP, client.player);
		}

		cir.setReturnValue(true);
	}
}
