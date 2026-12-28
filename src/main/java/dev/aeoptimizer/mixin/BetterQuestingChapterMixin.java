package dev.aeoptimizer.mixin;

import net.minecraft.command.ICommandSender;
import net.minecraft.nbt.NBTTagCompound;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.structureterminal.quest.HandyChapter;

/** World load, new worlds and /bq_admin default load all stage definitions here in BQ 3.8.96. */
@Pseudo
@Mixin(targets = "betterquesting.commands.admin.QuestCommandDefaults", remap = false)
public abstract class BetterQuestingChapterMixin {

    @Inject(method = "applyDatabase", at = @At("HEAD"), require = 0)
    private static void hn$appendChapter(ICommandSender sender, String name, NBTTagCompound database, boolean initial,
        CallbackInfoReturnable<Boolean> result) {
        HandyChapter.install(database);
    }
}
