package dev.xcolorful.customgun.core.developer;

public class PlannedRefactor {

    // 发声音包的逻辑，如果不整点活那干嘛不走原版playsound?
    public static final boolean ON_SEND_SOUND_MESSAGE = false;
    // 抽离客户端播放声音时的神秘数字(参数)
    @Deprecated(forRemoval = true) public static final boolean ON_MAGIC_CLIENT_SOUND_VOLUME = false;
    // 背包满时吐出物品
    public static final boolean ON_DROP_ITEM_ENTITY_INSTEAD = false;
    // 子弹消耗
    public static final boolean ON_CONSUME_AMMO = false;
    // 创造模式子弹限制
    @Deprecated(forRemoval = true) public static final boolean ON_CREATIVE_NO_AMMO_CHECK = false;
    // 瞄准时是否允许冲刺
    @Deprecated(forRemoval = true) public static final boolean SPRINT_ON_AIMING = false;
    // 装弹时是否允许冲刺
    @Deprecated(forRemoval = true) public static final boolean SPRINT_ON_RELOADING = false;
    // 是否启用向后兼容 (之后移到Forge config里)
    public static final boolean ENABLE_BACK_COMPATIBILITY = true;
    // Screen解耦 (Manager管理/post事件)
    public static final boolean ON_CREATE_SCREEN = false;
    // 将Assets pojo的data移到Data
    @Deprecated(forRemoval = true) public static final boolean MOVE_ASSETS_TO_DATA = true;
    // 粒子大小
    public static final float PARTICLE_SIZE = 0.05f;
    // 生成粒子(事件钩子)
    public static final boolean ON_SPAWN_BULLET_PARTICLE = false;
    // 子弹盒颜色
    public static final int MAGIC_AMMO_BOX_COLOR = 0x727d6b;
    // onProjectileTick (onGameTick)
    public static final boolean ON_PROJECTILE_TICK_EVENT = false;
    // onProjectileTickFinish (onGameTickFinish)
    public static final boolean ON_PROJECTILE_TICK_FINISH_EVENT = false;
    // 添加config来做一般Entity的击退 (扩展模组就应该直接注入IBulletVictimEntity而无需这个重构)
    public static final boolean ON_NON_BULLET_VICTIM_HIT = true;
    // scope数据(dev.xcolorful.customgun.client.resource.assets.display.AttachmentDisplay)从资源包移到数据包里，并且服务端可能还要加开镜后的散布减小
    public static final boolean MOVE_SCOPE_VIEW_INDEX_TO_CORE = false;
    // 专门处理刺刀范围
    public static final boolean SPECIAL_MELEE_RANGE_CALCULATION = false;
    // 获取上膛子弹数 (写进GunData里)
    public static final int GET_MAX_BARREL_AMMO = 1;
    // 缓存100个ItemStack，渲染的时候直接hash get (equal改成引用) 来查找，物品状态更新和过期清理都挂在client tick，如有必要可以上并发
    public static final boolean CACHE_ITEM_STACK_FOR_RENDER = false;
    // 统一枪械api，避免到处拉屎
    public static final boolean UNIFY_GUN_API = false;
    // 添加机制来在开火时/手动输入按键时才拉栓
    @Deprecated(forRemoval = true) public static final boolean AUTO_BOLT = true;
    // 是否启用内置的tick，用于自定义实体及减少不必要的一大堆entity tick (不会改成Capability的方式）
    @Deprecated(forRemoval = true) public static final boolean ENABLE_DEFAULT_SHOOTER_TICK = true;
    /*
    1.21.4 起原版改用 item model definition（assets/<ns>/items/*.json + special base 模型），
    special base 会被要求解析 "particle" 贴图槽。
    CGC 的 gun / attachment / ammo / ammo_box 共用 assets/customgun/models/item/geo_base.json，
    该模型只有 gui_light、没有 textures，于是每次启动都会报
    "Missing texture references in model customgun:item/geo_base: particle"。

    影响：仅物品实体被破坏时的碎屑粒子退回缺失贴图，枪本身的渲染不受影响，属日志噪音。
    修法：给 geo_base 补 "textures": {"particle": "..."}，精灵必须能进物品图集
    （新增 assets/customgun/textures/item/*.png，或直接引用 vanilla 的图集精灵）。
    1.21.1 及更早是旧的 BakedModel 体系，没有这个槽位，不需要处理。
     */
    public static final boolean ITEM_PARTICLE_WARN = false;
    // 等异步射击的设计确定且实装后再考虑这个问题
    public static final boolean SMOOTH_ZOOM_SCROLLING = false;
    // 数据包瞄具归零
    @Deprecated(forRemoval = true) public static final boolean SCOPE_ZEROING_DATA = true;
}
