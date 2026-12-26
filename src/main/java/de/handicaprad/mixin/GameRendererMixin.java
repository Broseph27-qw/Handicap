package de.handicaprad.mixin;

import de.handicaprad.Effects;
import de.handicaprad.Handicap;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Schaltet den Schwarz-Weiss-Filter ein. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Shadow
	@Final
	private List<Identifier> requestedPostEffects;

	@Inject(method = "update(Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
	private void handicaprad$gray(DeltaTracker deltaTracker, CallbackInfo ci) {
		if (!Effects.has(Handicap.SCHWARZWEISS)) return;
		Identifier gray = Identifier.fromNamespaceAndPath("handicaprad", "gray");
		requestedPostEffects.remove(gray);
		requestedPostEffects.add(gray);
	}
}
