package com.nebulavisual.mixin;

import com.nebulavisual.module.ModuleManager;
import com.nebulavisual.util.FriendTracker;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class MixinClientPlayerInteractionManager {

    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void nebula$onAttackEntity(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (!ModuleManager.isEnabled("no_friend_hit")) {
            return;
        }
        if (target instanceof PlayerEntity targetPlayer) {
            String name = targetPlayer.getName().getString();
            if (FriendTracker.isFriend(name)) {
                ci.cancel();
            }
        }
    }
}