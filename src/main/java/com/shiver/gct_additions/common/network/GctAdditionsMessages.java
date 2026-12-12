package com.shiver.gct_additions.common.network;

import com.shiver.gct_additions.common.data.GctAdditionsVariables;
import com.shiver.gct_additions.client.gui.GctAdditionsGuiNetwork;
import com.shiver.gct_additions.network.GctAdditionsNetwork;
import net.minecraftforge.fml.relauncher.Side;

public final class GctAdditionsMessages {
    private GctAdditionsMessages() {
    }

    public static void register() {
        GctAdditionsNetwork.register(GctAdditionsVariables.WorldSavedDataSyncMessageHandler.class,
                GctAdditionsVariables.WorldSavedDataSyncMessage.class, Side.CLIENT);
        GctAdditionsNetwork.register(SanitySyncMessage.Handler.class,
                SanitySyncMessage.class, Side.CLIENT);
        GctAdditionsGuiNetwork.registerMessages();
        GctAdditionsNetwork.register(ZethurLightningMessage.Handler.class, ZethurLightningMessage.class, Side.CLIENT);
        GctAdditionsNetwork.register(ArcaneDetonationMessage.Handler.class, ArcaneDetonationMessage.class, Side.CLIENT);
        GctAdditionsNetwork.register(ArcaneBiomeUpdateMessage.Handler.class, ArcaneBiomeUpdateMessage.class, Side.CLIENT);
        GctAdditionsNetwork.register(PlaguegazerBeamMessage.Handler.class, PlaguegazerBeamMessage.class, Side.CLIENT);
        GctAdditionsNetwork.register(FarRealmEnergyTransferMessage.Handler.class, FarRealmEnergyTransferMessage.class, Side.CLIENT);
    }
}
