package me.ronaldi2001.morecreativesections;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(Constants.MOD_ID)
public class MoreCreativeSections {

    public MoreCreativeSections() {

        if (FMLEnvironment.dist == Dist.CLIENT) {
            MoreCreativeSectionsClient.register();
        }
    }
}
