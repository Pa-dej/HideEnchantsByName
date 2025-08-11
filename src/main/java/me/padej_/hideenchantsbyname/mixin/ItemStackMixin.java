package me.padej_.hideenchantsbyname.mixin;

import me.padej_.hideenchantsbyname.HideEnchantsByName;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class ItemStackMixin {
    @Inject(method = "hasGlint", at = @At("HEAD"), cancellable = true)
    private void hideGlint(CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        String displayName = stack.getName().getString();
        Identifier id = Registries.ITEM.getId(stack.getItem());

        for (HideEnchantsByName.HiddenRule rule : HideEnchantsByName.hiddenRules) {
            if (displayName.equals(rule.name) && (rule.itemId == null || rule.itemId.equals(id))) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}