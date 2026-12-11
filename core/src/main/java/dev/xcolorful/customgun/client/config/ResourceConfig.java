package dev.xcolorful.customgun.client.config;

import dev.xcolorful.customgun.client.mixin.pack.PackMixin;
import dev.xcolorful.customgun.core.api.config.ClientModConfigTag;
import dev.xcolorful.customgun.core.api.config.IModConfigSpec;
import dev.xcolorful.customgun.core.api.config.IModConfigSpecBuilder;

public class ResourceConfig {
    /**
     * 包扫描早于 init，启动异常（mod 未构造）时 {@link PackMixin} 只能读到这里的默认值
     * <li>目前应该就游戏刚启动阶段会遇到读配置的问题，暂不需要全config统一赋初值</li>
     */
    public static IModConfigSpec<Boolean> IGNORE_VANILLA_PACK_COMPATIBILITY;

    static {
        IGNORE_VANILLA_PACK_COMPATIBILITY = new IModConfigSpec<Boolean>() {
            @Override
            public Boolean get() {
                return true;
            }

            @Override
            public void set(Boolean value) {
            }
        };
    }

    public static void init(IModConfigSpecBuilder builder) {
        builder.startBuild(ClientModConfigTag.resource_path);

        builder.addComments(ClientModConfigTag.ignoreVanillaPackCompatibility_comment);
        IGNORE_VANILLA_PACK_COMPATIBILITY = builder.addConfig(ClientModConfigTag.ignoreVanillaPackCompatibility_path, true);

        builder.addComments(ClientModConfigTag.enableLazyClientAssetLoad_comment);
        ENABLE_LAZY_CLIENT_ASSET_LOAD = builder.addConfig(ClientModConfigTag.enableLazyClientAssetLoad_path, true);

        builder.finishBuild();
    }

    // --------Deprecated--------

    @Deprecated(forRemoval = true) public static IModConfigSpec<Boolean> ENABLE_LAZY_CLIENT_ASSET_LOAD;
}