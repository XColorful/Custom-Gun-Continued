package dev.xcolorful.customgun.core.api.resource.assets.display;

import dev.xcolorful.customgun.core.api.resource.data.data.attachment._ScopeDataTag;

public class AttachmentDisplayTag extends _AssetsDisplayTag {

    // 模型
    public static final String LOD_DISPLAY = "lod_display"; public static final String LOD_DISPLAY_OLD1 = "lod";
    public static final String ADAPTER_NODE_NAME = "adapter_node_name"; public static final String ADAPTER_NODE_NAME_OLD1 = "adapter";

    // 显示
    @Deprecated public static final String ENABLE_SCOPE = _ScopeDataTag.ENABLE_SCOPE; @Deprecated public static final String ENABLE_SCOPE_OLD1 = "scope";
    @Deprecated public static final String ENABLE_SIGHT = _ScopeDataTag.ENABLE_SIGHT; @Deprecated public static final String ENABLE_SIGHT_OLD1 = "sight";
    @Deprecated public static final String SCOPE_ZOOM_SCALE = _ScopeDataTag.SCOPE_ZOOM_SCALE; @Deprecated public static final String SCOPE_ZOOM_SCALE_OLD1 = "zoom";
    @Deprecated public static final String SCOPE_VIEW_INDEX = _ScopeDataTag.SCOPE_VIEW_INDEX; @Deprecated public static final String SCOPE_VIEW_INDEX_OLD1 = "views";
    @Deprecated public static final String SCOPE_VIEW_FOV = _ScopeDataTag.SCOPE_VIEW_FOV; @Deprecated public static final String SCOPE_VIEW_FOV_OLD2 = "views_fov"; @Deprecated public static final String SCOPE_VIEW_FOV_OLD1 = "fov";
    public static final String SHOW_MUZZLE = "show_muzzle";
    public static final String SHOW_MOUNT = "show_mount";
    public static final String MODEL_NODE_TEXT_DISPLAY = GunDisplayTag.MODEL_NODE_TEXT_DISPLAY; public static final String MODEL_NODE_TEXT_DISPLAY_OLD1 = "text_show";
    public static final String LASER_DISPLAY = GunDisplayTag.LASER_DISPLAY; public static final String LASER_DISPLAY_OLD1 = "laser";
    public static final String ATTACHMENT_SOUNDS = "attachment_sounds"; public static final String ATTACHMENT_SOUNDS_OLD1 = "sounds";

    private AttachmentDisplayTag() {}
}
