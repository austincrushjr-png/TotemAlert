package totemalert.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import totemalert.TotemAlert;

@Mixin(ClientPacketListener.class)
public class PopMixin {
    // Event 35 = totem pop. Only react when it is your own player.
    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void totemalert$onPop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (packet.getEventId() == 35 && mc.level != null && packet.getEntity(mc.level) == mc.player) {
            TotemAlert.play("totem");
        }
    }
}
