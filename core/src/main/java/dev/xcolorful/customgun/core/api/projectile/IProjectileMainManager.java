/*
 * Go to BattleRoyale GameManager 的设计
 */

package dev.xcolorful.customgun.core.api.projectile;

import org.jetbrains.annotations.NotNull;

public interface IProjectileMainManager extends IProjectileSubManager {

    boolean registerRuntimeGroup(ProjectileManagerGroup projectileManagerGroup);

    /**
     * TODO 目前非线程安全，还没处理异步开枪设计
     */
    @NotNull ProjectileManagerGroup getProjectileManagerGroup(String managerGroupTag);
}
