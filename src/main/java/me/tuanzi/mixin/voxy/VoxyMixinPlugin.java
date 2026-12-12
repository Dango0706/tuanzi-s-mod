// 暂时注释：等待 Voxy 更新至 Minecraft 26.4
// package me.tuanzi.mixin.voxy;
// 
// import net.fabricmc.loader.api.FabricLoader;
// import org.objectweb.asm.tree.ClassNode;
// import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
// import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
// 
// import java.util.List;
// import java.util.Set;
// 
// /**
//  * Voxy 可选联动 Mixin 插件。
//  * 仅在检测到 Voxy 模组已加载时应用相关 Mixin，避免未安装 Voxy 时触发目标类加载异常。
//  */
// public class VoxyMixinPlugin implements IMixinConfigPlugin {
//     @Override
//     public void onLoad(String mixinPackage) {
//     }
// 
//     @Override
//     public String getRefMapperConfig() {
//         return null;
//     }
// 
//     @Override
//     public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
//         return FabricLoader.getInstance().isModLoaded("voxy");
//     }
// 
//     @Override
//     public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
//     }
// 
//     @Override
//     public List<String> getMixins() {
//         return null;
//     }
// 
//     @Override
//     public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
//     }
// 
//     @Override
//     public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
//     }
// }
