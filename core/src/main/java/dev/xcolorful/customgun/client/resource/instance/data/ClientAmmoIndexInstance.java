package dev.xcolorful.customgun.client.resource.instance.data;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.resource.ClientResourceApi;
import dev.xcolorful.customgun.client.init.ClientModEvent;
import dev.xcolorful.customgun.client.model.AmmoModelObject;
import dev.xcolorful.customgun.client.resource.assets.display.AmmoDisplay;
import dev.xcolorful.customgun.client.resource.assets.display._ModelTransform;
import dev.xcolorful.customgun.client.resource.assets.display.ammo._AmmoEntityDisplay;
import dev.xcolorful.customgun.client.resource.assets.display.ammo._AmmoParticle;
import dev.xcolorful.customgun.client.resource.assets.display.ammo._ShellDisplay;
import dev.xcolorful.customgun.client.resource.assets.model.BedrockModel;
import dev.xcolorful.customgun.core.resource.data.index.AmmoIndex;
import dev.xcolorful.customgun.core.resource.instance.PojoInstance;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.commands.arguments.ValidationWrapper;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlagSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.*;

public final class ClientAmmoIndexInstance extends PojoInstance<AmmoIndex> {

    private @Nullable AmmoModelObject ammoModel;
    private @Nullable AmmoModelObject ammoEntityModel;
    private @Nullable AmmoModelObject ammoShellModel;

    private AmmoDisplay ammoDisplayCache;
    private boolean ammoParticleLoaded = false;
    private @Nullable ParticleOptions ammoParticleOptionsCache;

    private ClientAmmoIndexInstance(@NotNull AmmoIndex pojo) {
        super(pojo);
    }

    public static @Nullable ClientAmmoIndexInstance fromPojo(AmmoIndex pojo) {
        if (pojo == null) return null;
        ClientAmmoIndexInstance instance = new ClientAmmoIndexInstance(pojo);
        if (!instance.isPojoValid()) return null;
        else return instance;
    }

    @Override public boolean resetCache() {
        var pojo = this.getPojo();

        this.ammoDisplayCache = ClientResourceApi.getAmmoDisplay(pojo.getDisplayIndexLocation());
        if (this.ammoDisplayCache == null) {
            CustomGun.LOGGER.debug("ClientAmmoIndexInstance: AmmoDisplay {} not found", pojo.getDisplayIndexLocation());
            return false;
        } else if (!this.ammoDisplayCache.isValid()) {
            CustomGun.LOGGER.debug("ClientAmmoIndexInstance: AmmoDisplay {} not valid", pojo.getDisplayIndexLocation());
            return false;
        }

        this.reloadAmmoParticleOption();

        @Nullable var modelLocation = this.ammoDisplayCache.getModelLocation();
        if (modelLocation != null) {
            @Nullable BedrockModel bedrockModel = ClientResourceApi.getBedrockModel(modelLocation);
            if (bedrockModel != null) {
                this.ammoModel = AmmoModelObject.fromPojo(bedrockModel);
                if (this.ammoModel == null) CustomGun.LOGGER.debug("ClientAmmoIndexInstance: Failed to create AmmoModelObject {}", modelLocation);
            } else {
                CustomGun.LOGGER.debug("ClientAmmoIndexInstance: BedrockModel {} not found", modelLocation);
            }
        }
        @Nullable _AmmoEntityDisplay ammoEntityDisplay = this.ammoDisplayCache.getAmmoEntityDisplay();
        if (ammoEntityDisplay != null) {
            @Nullable var entityModelLocation = ammoEntityDisplay.getModelLocation();
            @Nullable BedrockModel bedrockModel = ClientResourceApi.getBedrockModel(entityModelLocation);
            if (bedrockModel != null) {
                this.ammoEntityModel = AmmoModelObject.fromPojo(bedrockModel);
                if (this.ammoEntityModel == null) CustomGun.LOGGER.debug("ClientAmmoIndexInstance: Failed to create AmmoModelObject (for entity) {}", entityModelLocation);
            }
        }
        @Nullable _ShellDisplay shellDisplay = this.ammoDisplayCache.getShellDisplay();
        if (shellDisplay != null) {
            @Nullable var shellModelLocation = shellDisplay.getModelLocation();
            @Nullable BedrockModel bedrockModel = ClientResourceApi.getBedrockModel(shellModelLocation);
            if (bedrockModel != null) {
                this.ammoShellModel = AmmoModelObject.fromPojo(bedrockModel);
                if (this.ammoShellModel == null) CustomGun.LOGGER.debug("ClientAmmoIndexInstance: Failed to create AmmoModelObject (for shell) {}", shellModelLocation);
            }
        }

        return true;
    }
    @Override protected boolean isPojoValid() {
        if (!super.isPojoValid()) return false;

        return true;
    }
    private void reloadAmmoParticleOption() {
        if (!ClientModEvent.get().isLoggedOn()) return;
        this.ammoParticleLoaded = true;

        _AmmoParticle ammoParticle = this.ammoDisplayCache.getAmmoParticle();
        var particleRl = ammoParticle.getParticleLocation();
        try {
            // 26.4 起 readParticle 改为实例方法且需要 ParseContext
            this.ammoParticleOptionsCache = ParticleArgument.INSTANCE.parse(new StringReader(particleRl.toString()),
                    new ParseContext.Simple(PermissionSet.NO_PERMISSIONS,
                            CustomGun.getRegistryAccess(),
                            FeatureFlagSet.of(),
                            ValidationWrapper.Provider.IMMEDIATE));
        } catch (CommandSyntaxException e) {
            CustomGun.LOGGER.debug("ClientAmmoIndexInstance: ParticleArgument.readParticle({}) failed", particleRl, e);
        }
        if (this.ammoParticleOptionsCache == null) {
            CustomGun.LOGGER.debug("ClientAmmoIndexInstance: AmmoParticle {} not valid", particleRl);
        }
    }

    // --------Getter--------

    public AmmoDisplay getAmmoDisplay() {
        return this.ammoDisplayCache;
    }
    public @Nullable ParticleOptions getParticleOptions() {
        if (!this.ammoParticleLoaded) this.reloadAmmoParticleOption();
        return this.ammoParticleOptionsCache;
    }
    public @Nullable AmmoModelObject getAmmoModel() {
        return this.ammoModel;
    }
    public @Nullable AmmoModelObject getAmmoEntityModel() {
        return this.ammoEntityModel;
    }
    public @Nullable AmmoModelObject getAmmoShellModel() {
        return this.ammoShellModel;
    }

    // --------Deprecated--------

    @Deprecated public String getName() {
        return this.getPojo().getNameLang();
    }
    @Deprecated public String getTooltipKey() {
        return this.getPojo().getTooltipLang();
    }
    @Deprecated public int getStackSize() {
        return this.getPojo().getMaxStackSize();
    }
    @Deprecated public _AmmoParticle getParticle() {
        return this.ammoDisplayCache.getAmmoParticle();
    }
    @Deprecated public Color getTracerColor() {
        return this.ammoDisplayCache.getTracerColor();
    }
    @Deprecated public _ModelTransform getAmmoTransform() {
        return this.ammoDisplayCache.getModelTransform();
    }
}
